/* Ensure the Firefish controller is off after nfcd exits, including crashes. */
#define _GNU_SOURCE
#include <fcntl.h>
#include <stdio.h>
#include <sys/ioctl.h>
#include <unistd.h>

#define NFC_SET_PWR _IOW(0xe9, 0x01, unsigned int)

int main(void)
{
    int fd = open("/dev/nq-nci", O_RDWR | O_NONBLOCK | O_CLOEXEC);
    if (fd < 0) {
        perror("open /dev/nq-nci for power-off");
        return 1;
    }
    int result = ioctl(fd, NFC_SET_PWR, 0UL);
    if (result < 0)
        perror("NFC power-off");
    if (close(fd) < 0) {
        perror("close /dev/nq-nci");
        return 1;
    }
    if (result < 0)
        return 1;
    puts("Firefish NFC controller powered off.");
    return 0;
}
