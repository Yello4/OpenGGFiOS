#import <UIKit/UIKit.h>
#include <stdio.h>
typedef struct graal_isolate_t graal_isolate_t;
typedef struct graal_isolatethread_t graal_isolatethread_t;
int graal_create_isolate(void *params, graal_isolate_t **isolate, graal_isolatethread_t **thread);
int probe_run(graal_isolatethread_t *thread, int value);
void probe_log(const char *text) { NSLog(@"%s", text); }
int main(int argc, char *argv[]) {
    graal_isolate_t *isolate = NULL; graal_isolatethread_t *thread = NULL;
    if (graal_create_isolate(NULL, &isolate, &thread) != 0) return 1;
    return probe_run(thread, 41) == 42 ? 0 : 2;
}
