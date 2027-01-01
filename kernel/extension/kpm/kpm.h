/* SPDX-License-Identifier: GPL-2.0 */
#ifndef __KSU_H_EXTENSION_KPM
#define __KSU_H_EXTENSION_KPM

#include <linux/types.h>
#include "uapi/kpm.h"

/* Dispatch a kpm control op from userspace. */
int do_kpm(void __user *arg);

#endif /* __KSU_H_EXTENSION_KPM */
