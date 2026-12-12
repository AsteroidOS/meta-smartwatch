/*
 * istats-sink: registers android.frameworks.stats.IStats/default in the
 * Android container's servicemanager and drops every vendor atom.
 *
 * Vendor daemons on SW5100 watches (mcu_mgmtd, pixelstats) report metrics
 * through this AIDL interface. AsteroidOS runs no statsd consumer, so the
 * atoms have nowhere to go; without a provider, the clients wait for the
 * service once a second forever.
 *
 * SPDX-License-Identifier: MIT
 */

#include <gbinder.h>
#include <glib.h>
#include <glib-unix.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#define ISTATS_IFACE    "android.frameworks.stats.IStats"
#define ISTATS_INSTANCE ISTATS_IFACE "/default"

/* AIDL transaction codes: FIRST_CALL_TRANSACTION (1) + method id */
#define TX_REPORT_VENDOR_ATOM    1          /* oneway void reportVendorAtom(in VendorAtom) */
#define TX_GET_INTERFACE_HASH    0x00fffffe /* String getInterfaceHash(), id 16777213 */
#define TX_GET_INTERFACE_VERSION 0x00ffffff /* int getInterfaceVersion(), id 16777214 */

#ifndef ISTATS_VERSION
#define ISTATS_VERSION 1
#endif
#ifndef ISTATS_HASH
#define ISTATS_HASH "ee0b303cae7889e83a6a198c9b33781ad74ae633" /* frozen V1 */
#endif

static GBinderLocalReply *
istats_transact(GBinderLocalObject *obj, GBinderRemoteRequest *req,
                guint code, guint flags, int *status, void *user_data)
{
    GBinderLocalReply *reply;

    (void)req; (void)flags; (void)user_data;
    *status = GBINDER_STATUS_OK;

    switch (code) {
    case TX_REPORT_VENDOR_ATOM:
        return NULL; /* oneway: accepted and dropped */
    case TX_GET_INTERFACE_VERSION:
        reply = gbinder_local_object_new_reply(obj);
        gbinder_local_reply_append_int32(reply, 0); /* no exception */
        gbinder_local_reply_append_int32(reply, ISTATS_VERSION);
        return reply;
    case TX_GET_INTERFACE_HASH:
        reply = gbinder_local_object_new_reply(obj);
        gbinder_local_reply_append_int32(reply, 0);
        gbinder_local_reply_append_string16(reply, ISTATS_HASH);
        return reply;
    default:
        *status = GBINDER_STATUS_FAILED;
        return NULL;
    }
}

static gboolean quit(gpointer loop)
{
    g_main_loop_quit(loop);
    return G_SOURCE_REMOVE;
}

int main(int argc, char *argv[])
{
    const char *dev = argc > 1 ? argv[1] : "/dev/binder";
    const char *proto = argc > 2 ? argv[2] : "aidl3";
    GMainLoop *loop = g_main_loop_new(NULL, FALSE);
    GBinderServiceManager *sm;
    GBinderLocalObject *obj;
    int ret;

    sm = gbinder_servicemanager_new2(dev, proto, proto);
    if (!sm) {
        fprintf(stderr, "istats-sink: no servicemanager on %s\n", dev);
        return 1;
    }
    if (!gbinder_servicemanager_wait(sm, -1)) {
        fprintf(stderr, "istats-sink: servicemanager on %s not ready\n", dev);
        return 1;
    }

    obj = gbinder_servicemanager_new_local_object(sm, ISTATS_IFACE,
                                                  istats_transact, NULL);
    gbinder_local_object_set_stability(obj, GBINDER_STABILITY_VINTF);

    ret = gbinder_servicemanager_add_service_sync(sm, ISTATS_INSTANCE, obj);
    if (ret != GBINDER_STATUS_OK) {
        fprintf(stderr, "istats-sink: registering %s failed (%d)\n",
                ISTATS_INSTANCE, ret);
        return 1;
    }
    printf("istats-sink: %s registered on %s\n", ISTATS_INSTANCE, dev);
    fflush(stdout);

    g_unix_signal_add(SIGTERM, quit, loop);
    g_unix_signal_add(SIGINT, quit, loop);
    g_main_loop_run(loop);

    gbinder_local_object_unref(obj);
    gbinder_servicemanager_unref(sm);
    g_main_loop_unref(loop);
    return 0;
}
