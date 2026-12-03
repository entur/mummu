# mummu

Read-only API for stop place related NeTEx entities.

## Development

Before starting the application locally, make sure to download
a stop-place dataset from https://developer.entur.org/stops-and-timetable-data
and point to it with the `no.entur.mummu.data-file` property
in application.properties.

### Loading multiple datasets

Both `no.entur.mummu.data-file` and `no.entur.mummu.data-url` (`NETEX_DATA_URL` in helm)
accept a comma-separated list. All files are parsed into the same index, in the given order:

```
NETEX_DATA_URL: https://storage.googleapis.com/marduk-dev/tiamat/Full_latest.zip,https://example.org/other.zip
```

When URLs are given, the first is downloaded to `data-file` and the others next to it
with an index suffix (`netex_data-1.zip`, `netex_data-2.zip`, ...).

## API overview

https://developer.entur.org/stop-places-v1-read