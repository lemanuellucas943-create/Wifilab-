#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <sys/socket.h>
#include <sys/un.h>

int main(int argc, char **argv){
  if (argc < 3){ fprintf(stderr, "uso: wcli <socket> <comando>\n"); return 2; }

  struct sockaddr_un sa;
  memset(&sa, 0, sizeof(sa));
  sa.sun_family = AF_UNIX;
  strncpy(sa.sun_path, argv[1], sizeof(sa.sun_path) - 1);

  int fd = socket(AF_UNIX, SOCK_STREAM, 0);
  if (fd < 0){ perror("socket"); return 3; }
  if (connect(fd, (struct sockaddr *)&sa, sizeof(sa)) != 0){ perror("connect"); return 4; }

  char cmd[4096];
  cmd[0] = 0;
  for (int i = 2; i < argc; i++){
    strncat(cmd, argv[i], sizeof(cmd) - strlen(cmd) - 2);
    if (i + 1 < argc) strncat(cmd, " ", sizeof(cmd) - strlen(cmd) - 2);
  }
  strncat(cmd, "\n", sizeof(cmd) - strlen(cmd) - 1);

  if (write(fd, cmd, strlen(cmd)) < 0){ perror("write"); return 5; }

  char buf[8192];
  ssize_t n;
  while ((n = read(fd, buf, sizeof(buf))) > 0) write(1, buf, n);

  close(fd);
  return 0;
}
