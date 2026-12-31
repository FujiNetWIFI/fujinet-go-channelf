#!/usr/bin/env bash
# Writes the patches from an edited git copy of the staged tree (one commit
# "base", the edits uncommitted): export-patches.sh /path/to/tree
set -euo pipefail
out="$(cd "$(dirname "$0")" && pwd)/patches"
cd "$1"
one() { local f="$1"; shift; git diff --no-color --src-prefix=a/ --dst-prefix=b/ -- "$@" | sed "/^index /d" > "${out}/${f}"; }
one 0001-host-audio-and-pacing.patch core/chf/host.h core/chf/host.c
one 0002-mailbox-latency.patch core/chf/fujinet_cart.h core/chf/fujinet_cart.c core/chf/fujitcp_host.h core/chf/fujitcp_host.c
one 0003-session-additions.patch core/include/chfsession.h core/src/session.c core/src/session_internal.h core/src/input.c
one 0004-fujinet-runtime.patch core/src/fujinet_runtime.c
one 0005-exact-time-on-32-bit.patch core/chf/wide.h core/chf/machine.c
find "${out}" -size 0 -delete
