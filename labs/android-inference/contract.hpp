#pragma once
#include "sha256.hpp"
#include <cstdio>
#include <stdexcept>
#include <sys/stat.h>
#include <unistd.h>
#include <array>
#include <cstring>
#include <fcntl.h>
#include <memory>
#include <string>

namespace lab {
constexpr const char* engine="ba16f3f8c9ba560657c211d507039c3856d38d05";
constexpr const char* model_revision="23749fefcc72300e3a2ad315e1317431b06b590a";
constexpr const char* model_sha="9465e63a22add5354d9bb4b99e90117043c7124007664907259bd16d043bb031";
constexpr uint64_t model_bytes=639446688;
constexpr int context=512, max_tokens=48, threads=2, deadline_seconds=180;
struct CloseFile {void operator()(FILE* f) const { if(f) std::fclose(f); }};
using File=std::unique_ptr<FILE,CloseFile>;
inline const char* prompt(const std::string& id) {
    // Fixed synthetic source, never teacher/student records or arbitrary user input.
    if(id=="english") return "<|im_start|>user\nSource: Water freezes at zero degrees Celsius. Answer using only the source: At what temperature does water freeze?<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
    if(id=="filipino") return "<|im_start|>user\nSanggunian: Ang araw ay isang bituin. Batay lamang sa sanggunian, ano ang araw?<|im_end|>\n<|im_start|>assistant\n<think>\n\n</think>\n\n";
    throw std::runtime_error("Unknown synthetic case");
}
inline bool stable(const struct stat& a, const struct stat& b) {
    return a.st_dev==b.st_dev && a.st_ino==b.st_ino && a.st_size==b.st_size && a.st_mtim.tv_sec==b.st_mtim.tv_sec && a.st_mtim.tv_nsec==b.st_mtim.tv_nsec && a.st_ctim.tv_sec==b.st_ctim.tv_sec && a.st_ctim.tv_nsec==b.st_ctim.tv_nsec;
}
inline File verified_model(const char* path, bool (*cancel)()) {
    // Non-blocking open prevents hanging on a FIFO; no symlink traversal in the final component.
    int fd=open(path,O_RDONLY|O_CLOEXEC|O_NOFOLLOW|O_NONBLOCK);
    if(fd<0) throw std::runtime_error("Cannot open candidate regular file");
    FILE* raw=fdopen(fd,"rb");
    if(!raw){close(fd);throw std::runtime_error("Cannot read candidate");}
    File f(raw); struct stat before{},after{};
    if(fstat(fd,&before)||!S_ISREG(before.st_mode)||uint64_t(before.st_size)!=model_bytes|| (before.st_mode & 0222)) throw std::runtime_error("Require exact-size read-only regular candidate");
    if(cancel()) throw std::runtime_error("Cancelled");
    unsigned char header[8]{};
    const unsigned char want[8]={'G','G','U','F',3,0,0,0};
    if(fread(header,1,8,f.get())!=8||std::memcmp(header,want,8)) throw std::runtime_error("Not GGUF v3");
    Sha256 hash; hash.update(header,8); uint64_t total=8;
    std::array<unsigned char,65536> buf{};
    while(total<model_bytes) {
        if(cancel()) throw std::runtime_error("Cancelled");
        const auto n=fread(buf.data(),1,std::min<uint64_t>(buf.size(),model_bytes-total),f.get());
        if(!n) throw std::runtime_error("Truncated candidate");
        hash.update(buf.data(),n);total+=n;
    }
    if(fgetc(f.get())!=EOF||ferror(f.get())||fstat(fd,&after)||!stable(before,after)||hash.hex()!=model_sha) throw std::runtime_error("Candidate integrity mismatch");
    if(cancel()) throw std::runtime_error("Cancelled");
    if(fseek(f.get(),0,SEEK_SET)) throw std::runtime_error("Cannot rewind verified candidate");
    return f;
}
}
