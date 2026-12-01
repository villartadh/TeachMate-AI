#include "contract.hpp"
#include <iostream>
#include <vector>
#include <cstdlib>
static void check(bool value){if(!value)throw std::runtime_error("contract failure");}
static bool cancelled(){return true;}
static int polls=0; static bool cancel_midway(){return ++polls>3;}
int main(){
    Sha256 h; check(h.hex()=="e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
    h.update("a",1);h.update("bc",2);check(h.hex()=="ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
    Sha256 million;std::string a(1000,'a');for(int i=0;i<1000;++i)million.update(a.data(),a.size());check(million.hex()=="cdc76e5c9914fb9281a1c7e284d73e67f1809a48a497200e046d39ccc7112cd0");
    Sha256 boundary;const char* v="abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq";boundary.update(v,std::strlen(v));check(boundary.hex()=="248d6a61d20638b8e5c026930c3e6039a33ce45964ff2167f6ecedd419db06c1");
    check(std::string(lab::prompt("english")).find("zero degrees Celsius")!=std::string::npos);
    check(std::string(lab::prompt("filipino")).find("isang bituin")!=std::string::npos);
    bool rejected=false;try{lab::prompt("teacher data");}catch(const std::runtime_error&){rejected=true;}check(rejected);
    char path[]="/tmp/tm-lab-contract-XXXXXX"; // host-only contract test
    int fd=mkstemp(path);check(fd>=0);check(ftruncate(fd,lab::model_bytes)==0);check(fchmod(fd,0400)==0);close(fd);
    rejected=false;try{lab::verified_model(path,cancelled);}catch(const std::runtime_error& e){rejected=std::string(e.what())=="Cancelled";}check(rejected);
    rejected=false;try{lab::verified_model(path,[](){return false;});}catch(const std::runtime_error& e){rejected=std::string(e.what())=="Not GGUF v3";}check(rejected);
    // A correctly shaped sparse file is still not the pinned weight file.
    check(chmod(path,0600)==0);
    fd=open(path,O_WRONLY);check(fd>=0);const unsigned char header[8]={'G','G','U','F',3,0,0,0};
    check(write(fd,header,8)==8);check(fchmod(fd,0400)==0);close(fd);
    rejected=false;try{lab::verified_model(path,cancel_midway);}catch(const std::runtime_error& e){rejected=std::string(e.what())=="Cancelled";}check(rejected);
    rejected=false;try{lab::verified_model(path,[](){return false;});}catch(const std::runtime_error& e){rejected=std::string(e.what())=="Candidate integrity mismatch";}check(rejected);
    check(chmod(path,0600)==0);
    rejected=false;try{lab::verified_model(path,[](){return false;});}catch(const std::runtime_error& e){rejected=std::string(e.what())=="Require exact-size read-only regular candidate";}check(rejected);
    const std::string link=std::string(path)+".link";check(symlink(path,link.c_str())==0);
    rejected=false;try{lab::verified_model(link.c_str(),[](){return false;});}catch(const std::runtime_error& e){rejected=std::string(e.what())=="Cannot open candidate regular file";}check(rejected);
    unlink(link.c_str());unlink(path);
    std::cout<<"PASS pinned candidate digest, synthetic input, cancellation and header contracts\n";
}
