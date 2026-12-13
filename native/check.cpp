#include <cstdio>
#include <cstdlib>
extern "C" int jarvis_answer(const char *,const char *,char *,int,int);
int main(int argc,char **argv) {
    if (argc!=2) return 2;
    char answer[16385]={};
    int n=jarvis_answer(argv[1],"<|im_start|>system\nTürkçe kısa yanıt ver.<|im_end|>\n<|im_start|>user\nTürkiye'nin başkenti neresidir?<|im_end|>\n<|im_start|>assistant\n",answer,16384,0);
    if(n<=0) return 1;
    puts(answer);
}
