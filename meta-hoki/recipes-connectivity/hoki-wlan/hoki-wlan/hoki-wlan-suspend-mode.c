#include <stdio.h>
#include <string.h>
#include <unistd.h>
#include <sys/ioctl.h>
#include <sys/socket.h>
#include <net/if.h>
#include <linux/sockios.h>

struct priv_cmd {
	char *buf;
	int used_len;
	int total_len;
};

int main(int argc, char **argv)
{
	char cmd[32];
	struct priv_cmd priv;
	struct ifreq ifr;
	int fd, ret;

	if (argc != 3 || (strcmp(argv[2], "0") && strcmp(argv[2], "1"))) {
		fprintf(stderr, "usage: %s <interface> 0|1\n", argv[0]);
		return 2;
	}

	snprintf(cmd, sizeof(cmd), "SETSUSPENDMODE %s", argv[2]);
	priv.buf = cmd;
	priv.used_len = strlen(cmd) + 1;
	priv.total_len = sizeof(cmd);

	memset(&ifr, 0, sizeof(ifr));
	strncpy(ifr.ifr_name, argv[1], IFNAMSIZ - 1);
	ifr.ifr_data = (void *)&priv;

	fd = socket(AF_INET, SOCK_DGRAM, 0);
	if (fd < 0) {
		perror("socket");
		return 1;
	}
	ret = ioctl(fd, SIOCDEVPRIVATE + 1, &ifr);
	if (ret < 0)
		perror(argv[1]);
	close(fd);
	return ret < 0;
}
