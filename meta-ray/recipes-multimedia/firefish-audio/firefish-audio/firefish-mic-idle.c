/* SPDX-License-Identifier: MIT */
/* Restore only the three verified Firefish capture controls after PA exits. */
#include <alsa/asoundlib.h>
#include <errno.h>
#include <stdbool.h>
#include <stdio.h>
#include <string.h>

struct control_setting {
    const char *name;
    snd_ctl_elem_type_t type;
    long value;
};

static int apply_setting(snd_ctl_t *ctl, const struct control_setting *setting,
                         bool check_only)
{
    snd_ctl_elem_info_t *info;
    snd_ctl_elem_value_t *value;
    snd_ctl_elem_id_t *id;
    unsigned int enum_value = 0;
    int err;

    snd_ctl_elem_info_alloca(&info);
    snd_ctl_elem_value_alloca(&value);
    snd_ctl_elem_id_alloca(&id);
    snd_ctl_elem_info_set_interface(info, SND_CTL_ELEM_IFACE_MIXER);
    snd_ctl_elem_info_set_name(info, setting->name);
    err = snd_ctl_elem_info(ctl, info);
    if (err < 0)
        return err;
    if (snd_ctl_elem_info_get_type(info) != setting->type ||
        snd_ctl_elem_info_get_count(info) != 1 ||
        !snd_ctl_elem_info_is_writable(info))
        return -EINVAL;
    snd_ctl_elem_info_get_id(info, id);
    snd_ctl_elem_value_set_id(value, id);

    if (setting->type == SND_CTL_ELEM_TYPE_ENUMERATED) {
        unsigned int items = snd_ctl_elem_info_get_items(info);
        bool found = false;
        for (unsigned int i = 0; i < items; ++i) {
            snd_ctl_elem_info_set_item(info, i);
            err = snd_ctl_elem_info(ctl, info);
            if (err < 0)
                return err;
            if (!strcmp(snd_ctl_elem_info_get_item_name(info), "ZERO")) {
                enum_value = i;
                found = true;
                break;
            }
        }
        if (!found)
            return -EINVAL;
        snd_ctl_elem_value_set_enumerated(value, 0, enum_value);
    } else if (setting->type == SND_CTL_ELEM_TYPE_INTEGER) {
        if (setting->value < snd_ctl_elem_info_get_min(info) ||
            setting->value > snd_ctl_elem_info_get_max(info))
            return -ERANGE;
        snd_ctl_elem_value_set_integer(value, 0, setting->value);
    } else {
        snd_ctl_elem_value_set_boolean(value, 0, setting->value);
    }
    if (check_only)
        return 0;
    err = snd_ctl_elem_write(ctl, value);
    if (err < 0)
        return err;
    err = snd_ctl_elem_read(ctl, value);
    if (err < 0)
        return err;
    if (setting->type == SND_CTL_ELEM_TYPE_ENUMERATED)
        return snd_ctl_elem_value_get_enumerated(value, 0) == enum_value ? 0 : -EIO;
    if (setting->type == SND_CTL_ELEM_TYPE_INTEGER)
        return snd_ctl_elem_value_get_integer(value, 0) == setting->value ? 0 : -EIO;
    return snd_ctl_elem_value_get_boolean(value, 0) == setting->value ? 0 : -EIO;
}

int main(int argc, char **argv)
{
    bool check_only;
    snd_ctl_t *ctl = NULL;
    int result = 0;
    const struct control_setting settings[] = {
        {"MultiMedia1 Mixer TERT_MI2S_TX", SND_CTL_ELEM_TYPE_BOOLEAN, 0},
        {"DEC1 MUX", SND_CTL_ELEM_TYPE_ENUMERATED, 0},
        {"DEC1 Volume", SND_CTL_ELEM_TYPE_INTEGER, 84}
    };
    if (argc != 2 || (strcmp(argv[1], "--check") && strcmp(argv[1], "--restore"))) {
        fprintf(stderr, "Usage: %s --check | --restore\n", argv[0]);
        return 2;
    }
    check_only = !strcmp(argv[1], "--check");
    int err = snd_ctl_open(&ctl, "hw:0", 0);
    if (err < 0) {
        fprintf(stderr, "Open Firefish mixer: %s\n", snd_strerror(err));
        return 1;
    }
    for (unsigned int i = 0; i < sizeof(settings) / sizeof(settings[0]); ++i) {
        err = apply_setting(ctl, &settings[i], check_only);
        if (err < 0) {
            fprintf(stderr, "%s: %s\n", settings[i].name, snd_strerror(err));
            result = 1;
        }
    }
    err = snd_ctl_close(ctl);
    if (err < 0) {
        fprintf(stderr, "Close Firefish mixer: %s\n", snd_strerror(err));
        result = 1;
    }
    if (!result)
        puts(check_only ? "Firefish capture control schema verified (no writes)." :
                          "Firefish capture controls restored and read back.");
    return result;
}
