/* SPDX-License-Identifier: GPL-2.0-only WITH Linux-syscall-note */
#ifndef __KSU_UAPI_KPM_H
#define __KSU_UAPI_KPM_H

#include <linux/types.h>

/* KPM (Kernel Patch Module) control codes, forwarded to the KernelPatch host. */
static const __u32 SUKISU_KPM_LOAD = 1;
static const __u32 SUKISU_KPM_UNLOAD = 2;
static const __u32 SUKISU_KPM_NUM = 3;
static const __u32 SUKISU_KPM_LIST = 4;
static const __u32 SUKISU_KPM_INFO = 5;
static const __u32 SUKISU_KPM_CONTROL = 6;
static const __u32 SUKISU_KPM_VERSION = 7;
/* Optional event-aware load used for boot-stage modules. */
static const __u32 SUKISU_KPM_LOAD_EVENT = 8;
/*
 * Reports which host currently serves the KPM ABI:
 *   SUKISU_KPM_HOST_BOOT_IMAGE  kpimg embedded in the boot kernel
 *   SUKISU_KPM_HOST_MODULE      a separately insmod'ed kpm host
 * Hosts older than this op answer -EOPNOTSUPP.
 */
static const __u32 SUKISU_KPM_HOST = 9;
#define SUKISU_KPM_HOST_BOOT_IMAGE 1u
#define SUKISU_KPM_HOST_MODULE 2u

/* Optional machine-readable command catalog for loaded modules. */
static const __u32 SUKISU_KPM_COMMANDS = 10;
/* ctl0 with a user output buffer; arg2 is ksu_kpm_control_out_cmd. */
static const __u32 SUKISU_KPM_CONTROL_OUT = 11;
/* Per-module raw configuration; arg1 points to ksu_kpm_config_cmd. */
static const __u32 SUKISU_KPM_CONFIG = 12;
#define SUKISU_KPM_CONFIG_GID 0u
#define SUKISU_KPM_CONFIG_SET 1u
#define SUKISU_KPM_CONFIG_CLEAR 2u

/* arg1 payload for SUKISU_KPM_CONFIG. All pointers are user pointers. */
struct ksu_kpm_config_cmd {
    __u32 subop;        /* 0 GID, 1 SET, 2 CLEAR */
    __u32 reserved;     /* must be zero */
    __aligned_u64 name; /* module id, NUL-terminated */
    __aligned_u64 data; /* raw config text, SET only */
    __aligned_u64 len;  /* config length, SET only */
};

/* arg2 payload for SUKISU_KPM_CONTROL_OUT. */
struct ksu_kpm_control_out_cmd {
    __aligned_u64 args;
    __aligned_u64 out;
    __aligned_u64 outlen;
};

struct ksu_kpm_cmd {
    __aligned_u64 control_code;
    __aligned_u64 arg1;
    __aligned_u64 arg2;
    __aligned_u64 result_code;
};

/* arg2 payload for SUKISU_KPM_LOAD_EVENT. Both fields are user pointers. */
struct ksu_kpm_load_event_cmd {
    __aligned_u64 args;
    __aligned_u64 event;
};

#endif /* __KSU_UAPI_KPM_H */
