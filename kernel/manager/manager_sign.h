#ifndef MANAGER_SIGN_H
#define MANAGER_SIGN_H

// tiann/KernelSU
#define EXPECTED_SIZE_OFFICIAL 0x033b
#define EXPECTED_HASH_OFFICIAL "c371061b19d8c7d7d6133c6a9bafe198fa944e50c1b31c9d8daa8d7f1fc2d2d6"

// Baka-SU/BakaSU
#define EXPECTED_SIZE_BAKASU 0x377
#define EXPECTED_HASH_BAKASU "d3469712b6214462764a1d8d3e5cbe1d6819a0b629791b9f4101867821f1df64"

// KOWX712/KernelSU
#define EXPECTED_SIZE_KOWX712 0x375
#define EXPECTED_HASH_KOWX712 "484fcba6e6c43b1fb09700633bf2fb4758f13cb0b2f4457b80d075084b26c588"

// WebKSU（shichumo/ReSukiSU fork）—— 用 webksu.jks 签名的管理器 APK
// 证书 DER 885 字节(0x375)，sha256 由证书文件算出；改签名密钥时必须同步更新这里
#define EXPECTED_SIZE_WEBKSU 0x375
#define EXPECTED_HASH_WEBKSU "69835c2696e39c2d3189d7c0c035741c609f86232f8ee919e3cf3354c017c511"

typedef struct {
    unsigned size;
    const char *sha256;
} apk_sign_key_t;

#endif /* MANAGER_SIGN_H */
