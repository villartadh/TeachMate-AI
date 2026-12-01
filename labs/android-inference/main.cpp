#include "contract.hpp"
#include "llama.h"
#include <atomic>
#include <chrono>
#include <csignal>
#include <fstream>
#include <iostream>
#include <memory>
#include <sys/resource.h>
#include <vector>

namespace {
using Clock=std::chrono::steady_clock;
static_assert(std::atomic<bool>::is_always_lock_free);
std::atomic<bool> stopping{false};
void stop(int){stopping.store(true,std::memory_order_relaxed);}
bool stopped(){return stopping.load(std::memory_order_relaxed);}
bool abort_decode(void*){return stopped();}
bool continue_load(float,void*){return !stopped();}
long ms(Clock::time_point a,Clock::time_point b){return std::chrono::duration_cast<std::chrono::milliseconds>(b-a).count();}
void require(bool ok,const char* why){if(!ok)throw std::runtime_error(why);}
void cancellation(){require(!stopped(),"Cancelled");}
long available_kib(){
    std::ifstream in("/proc/meminfo");std::string line;
    while(std::getline(in,line)) if(line.rfind("MemAvailable:",0)==0){
        const char* value=line.c_str()+13; char* end=nullptr; long n=std::strtol(value,&end,10);
        if(end!=value&&n>0)return n;
    }
    return -1;
}
struct Backend { Backend(){llama_backend_init();} ~Backend(){llama_backend_free();} };
void batch_set(llama_batch_ext* batch,const llama_token* tokens,int n,llama_pos start){
    llama_batch_ext_clear(batch);
    for(int i=0;i<n;++i){
        int idx=llama_batch_ext_add_token(batch,0,tokens[i]);llama_pos pos=start+i;
        require(idx>=0 && llama_batch_ext_set_pos(batch,idx,&pos),"Batch position failed");
        require(llama_batch_ext_set_output_logits(batch,idx,i==n-1),"Batch logits failed");
    }
}
std::string hex_bytes(const std::string& s){
    const char* digits="0123456789abcdef"; std::string out; out.reserve(s.size()*2);
    for(unsigned char c:s){out+=digits[c>>4];out+=digits[c&15];}return out;
}
}
int main(int argc,char** argv){
    // No arbitrary prompts, no network service, no teacher data or persistent state.
    if(argc==2 && std::string(argv[1])=="--identity"){
        std::cout<<"engine="<<lab::engine<<"\nmodel_revision="<<lab::model_revision<<"\nmodel_sha256="<<lab::model_sha<<"\nmodel_bytes="<<lab::model_bytes<<"\ncontext="<<lab::context<<"\nmax_tokens="<<lab::max_tokens<<"\nthreads="<<lab::threads<<"\nmodel_loaded=false\n";
        return 0;
    }
    if(argc==2 && std::string(argv[1])=="--backend-check"){
        try{
            Backend backend;
            require(ggml_backend_dev_by_type(GGML_BACKEND_DEVICE_TYPE_CPU)!=nullptr,"No CPU backend");
            require(!llama_supports_gpu_offload()&&!llama_supports_rpc(),"Non-CPU backend refused");
            std::cout<<"PASS cpu_backend=true gpu_offload=false rpc=false model_loaded=false\n";return 0;
        }catch(const std::exception& e){std::cerr<<"REFUSED: "<<e.what()<<"\n";return 1;}
    }
    if(argc!=4||std::string(argv[1])!="--synthetic-case"){std::cerr<<"Usage: teachmate-inference-lab --identity | --backend-check | --synthetic-case english|filipino READ_ONLY_PINNED_MODEL\n";return 2;}
    std::signal(SIGINT,stop);std::signal(SIGTERM,stop);
    // Hard wall-clock kill protects the isolated process even if native work does not return.
    alarm(lab::deadline_seconds);
    try {
        const std::string case_id=argv[2];const char* input=lab::prompt(case_id);
        auto start=Clock::now();auto file=lab::verified_model(argv[3],stopped);auto verified=Clock::now();
        const long mem=available_kib();require(mem>=1572864,"Insufficient or unknown available RAM for experimental trial");
        cancellation();
        Backend backend;
        require(!llama_supports_gpu_offload()&&!llama_supports_rpc(),"Non-CPU backend refused");
        auto mp=llama_model_default_params(); mp.n_gpu_layers=0;mp.load_mode=LLAMA_LOAD_MODE_MMAP;
        mp.progress_callback=continue_load;mp.progress_callback_user_data=nullptr;mp.check_tensors=true;
        std::unique_ptr<llama_model,decltype(&llama_model_free)> model(llama_model_load_from_file_ptr(file.get(),mp),llama_model_free);
        cancellation();require(bool(model),"Pinned model load failed");
        require(!llama_model_has_encoder(model.get())&&llama_model_has_decoder(model.get()),"Unexpected model architecture");
        auto loaded=Clock::now();
        const auto* vocab=llama_model_get_vocab(model.get());
        std::vector<llama_token> tokens(lab::context-lab::max_tokens);
        int n=llama_tokenize(vocab,input,std::strlen(input),tokens.data(),tokens.size(),false,true);
        require(n>0&&n+lab::max_tokens<=lab::context,"Prompt token limit exceeded");
        auto cp=llama_context_default_params();cp.n_ctx=lab::context;cp.n_batch=lab::context;cp.n_ubatch=lab::context;cp.n_seq_max=1;
        cp.n_threads=lab::threads;cp.n_threads_batch=lab::threads;cp.offload_kqv=false;cp.op_offload=false;cp.abort_callback=abort_decode;cp.abort_callback_data=nullptr;
        std::unique_ptr<llama_context,decltype(&llama_free)> ctx(llama_init_from_model(model.get(),cp),llama_free);
        require(bool(ctx),"Context creation failed");require(llama_n_ctx(ctx.get())>=unsigned(n+lab::max_tokens)&&llama_n_ctx(ctx.get())<=unsigned(lab::context),"Unexpected context size");
        std::unique_ptr<llama_sampler,decltype(&llama_sampler_free)> sampler(llama_sampler_init_greedy(),llama_sampler_free);
        std::unique_ptr<llama_batch_ext,decltype(&llama_batch_ext_free)> batch(llama_batch_ext_init(ctx.get()),llama_batch_ext_free);
        require(bool(sampler)&&bool(batch),"Sampler/batch creation failed");
        int pos=0,count=0;std::string output;bool eog=false;long ttft=-1;
        auto generation=Clock::now();batch_set(batch.get(),tokens.data(),n,pos);
        for(int i=0;i<lab::max_tokens;++i){
            cancellation();require(llama_process(ctx.get(),LLAMA_PROCESS_TYPE_DECODE,batch.get())==0,"Native decode failed");cancellation();pos+=n;
            const auto token=llama_sampler_sample(sampler.get(),ctx.get(),-1);
            require(token>=0 && token<llama_vocab_n_tokens(vocab),"Invalid sampled token");
            if(llama_vocab_is_eog(vocab,token)){eog=true;break;}
            char bytes[512];const int size=llama_token_to_piece(vocab,token,bytes,sizeof(bytes),0,false);
            require(size>=0&&size<=int(sizeof(bytes))&&output.size()+size<=8192,"Output limit exceeded");
            output.append(bytes,size);++count;
            if(ttft<0)ttft=ms(generation,Clock::now());
            batch_set(batch.get(),&token,1,pos);n=1;
        }
        auto done=Clock::now();cancellation();require(count>0&&!output.empty(),"No generated text");
        struct rusage usage{};require(getrusage(RUSAGE_SELF,&usage)==0,"Resource measurement failed");
        // Hex avoids malformed UTF-8 and terminal escapes. Only fixed synthetic output is recorded.
        std::cout<<"RESULT synthetic_only=true case="<<case_id<<" model_sha256="<<lab::model_sha
                 <<" verify_ms="<<ms(start,verified)<<" load_ms="<<ms(verified,loaded)<<" first_token_ms="<<ttft
                 <<" generation_ms="<<ms(generation,done)<<" tokens="<<count<<" eog="<<(eog?"true":"false")
                 <<" mem_available_before_kib="<<mem<<" peak_rss_kib="<<usage.ru_maxrss
                 <<" output_hex="<<hex_bytes(output)<<"\n";
        return 0;
    } catch(const std::exception& e){std::cerr<<"REFUSED: "<<e.what()<<"\n";return stopped()?130:1;}
}
