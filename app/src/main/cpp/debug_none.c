/*
 * debug_none -- the debugger's side of the session, in an app without one.
 *
 * Copyright (C) 2026 Thomas Cherryhomes
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
#include <stddef.h>

#include "session_internal.h"
#include "chfdebug.h"

chfdebug *chfdebug_get(chfsession *s) { (void)s; return NULL; }
void chfdebug_attach(chfdebug *d) { (void)d; }
void chfdebug_stop(chfdebug *d) { (void)d; }
void chfdebug_trace_fujinet(struct chfsession *s) { (void)s; }
void chfdebug_before_power_cycle(struct chfsession *s) { (void)s; }
void chfdebug_after_power_cycle(struct chfsession *s) { (void)s; }
void chfdebug_destroy(struct chfsession *s) { (void)s; }
