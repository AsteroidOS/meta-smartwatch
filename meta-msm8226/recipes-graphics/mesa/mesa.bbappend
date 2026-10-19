# Adreno 305 (a3xx) through freedreno
PACKAGECONFIG:append:msm8226-mainline = " gallium freedreno"
# Qt's wayland compositor shares client GPU buffers through wl_drm
# (EGL_WL_bind_wayland_display); its linux-dmabuf server integration is
# protocol v3, which gives Mesa >= 25 clients no render device, so without
# this every app silently falls back to softpipe (225 MB RSS, unusable).
EXTRA_OEMESON:append:msm8226-mainline = " -Dlegacy-wayland=bind-wayland-display"
