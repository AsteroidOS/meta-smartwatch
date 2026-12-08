# Answer Android property lookups from a per-process cache instead of asking
# init over its socket each time. Each value is reused for up to 10 s
# (HYBRIS_PROPERTY_CACHE_TIMEOUT_SECS).
EXTRA_OECONF:append:sawfish = " --enable-property-cache"
