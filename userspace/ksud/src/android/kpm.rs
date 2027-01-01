// KPM (Kernel Patch Module) operations.
//
// Reached through KSU_IOCTL_KPM; the payload is a struct ksu_kpm_cmd which is
// forwarded by the kernel to the KernelPatch host (kpimg embedded in the boot
// image) through its kernel-only bridge.

use anyhow::{Context, Result, bail};
use std::ffi::CString;

use crate::android::ksucalls;
use crate::android::uapi;

// KernelPatch's kernel-only KPM bridge caps output buffers at 4096 bytes;
// larger buffers are rejected with -EINVAL by the host.
const OUTPUT_BUF_SIZE: usize = 4096;
const INFO_BUF_SIZE: usize = 256;
const TEXT_BUF_SIZE: usize = 1024;

#[derive(clap::Subcommand, Debug, Clone)]
pub enum KpmOp {
    /// Load a .kpm module file
    Load {
        path: String,
        #[arg(default_value = "")]
        args: String,
    },
    /// Unload a loaded KPM module
    Unload { name: String },
    /// List loaded KPM modules
    List,
    /// Show information about a loaded KPM module
    Info { name: String },
    /// Send a control command to a loaded KPM module
    Control {
        name: String,
        #[arg(default_value = "")]
        args: String,
    },
    /// Run a control command and print its output
    Run {
        name: String,
        #[arg(default_value = "")]
        args: String,
    },
    /// Print the number of loaded KPM modules
    Num,
    /// Print the KPM host version
    Version,
    /// Print the KPM host identity (boot image or module)
    Host,
}

fn kpm_io(control_code: u32, arg1: u64, arg2: u64) -> Result<i32> {
    let mut result: i32 = 0;
    let mut cmd = uapi::ksu_kpm_cmd {
        control_code: control_code as u64,
        arg1,
        arg2,
        result_code: &mut result as *mut i32 as u64,
    };
    ksucalls::kpm_io(&mut cmd)?;
    Ok(result)
}

fn cstring(s: &str) -> Result<CString> {
    CString::new(s).context("string contains an interior NUL byte")
}

fn ensure_ok(op: &str, ret: i32) -> Result<i32> {
    if ret < 0 {
        bail!("{op} failed: {ret}");
    }
    Ok(ret)
}

fn read_text(code: u32, size: usize, op: &str) -> Result<String> {
    let mut buf = vec![0u8; size];
    let ret = kpm_io(code, buf.as_mut_ptr() as u64, size as u64)?;
    if ret < 0 {
        bail!("{op} failed: {ret}");
    }
    let end = buf.iter().position(|&b| b == 0).unwrap_or(buf.len());
    Ok(String::from_utf8_lossy(&buf[..end]).into_owned())
}

pub fn run_command(op: KpmOp) -> Result<()> {
    match op {
        KpmOp::Load { path, args } => {
            let path_c = cstring(&path)?;
            let args_c = if args.is_empty() { None } else { Some(cstring(&args)?) };
            let ret = kpm_io(
                uapi::SUKISU_KPM_LOAD,
                path_c.as_ptr() as u64,
                args_c.as_ref().map_or(0, |c| c.as_ptr() as u64),
            )?;
            ensure_ok("kpm load", ret)?;
            println!("loaded");
        }
        KpmOp::Unload { name } => {
            let name_c = cstring(&name)?;
            let ret = kpm_io(uapi::SUKISU_KPM_UNLOAD, name_c.as_ptr() as u64, 0)?;
            ensure_ok("kpm unload", ret)?;
            println!("unloaded");
        }
        KpmOp::List => {
            let mut buf = vec![0u8; OUTPUT_BUF_SIZE];
            let ret = kpm_io(
                uapi::SUKISU_KPM_LIST,
                buf.as_mut_ptr() as u64,
                buf.len() as u64,
            )?;
            if ret < 0 {
                bail!("kpm list failed: {ret}");
            }
            let n = (ret as usize).min(buf.len());
            print!("{}", String::from_utf8_lossy(&buf[..n]));
        }
        KpmOp::Info { name } => {
            let name_c = cstring(&name)?;
            let mut buf = vec![0u8; INFO_BUF_SIZE];
            let ret = kpm_io(
                uapi::SUKISU_KPM_INFO,
                name_c.as_ptr() as u64,
                buf.as_mut_ptr() as u64,
            )?;
            if ret < 0 {
                bail!("kpm info failed: {ret}");
            }
            let end = buf.iter().position(|&b| b == 0).unwrap_or(buf.len());
            println!("{}", String::from_utf8_lossy(&buf[..end]));
        }
        KpmOp::Control { name, args } => {
            let name_c = cstring(&name)?;
            let args_c = cstring(&args)?;
            let ret = kpm_io(
                uapi::SUKISU_KPM_CONTROL,
                name_c.as_ptr() as u64,
                args_c.as_ptr() as u64,
            )?;
            if ret < 0 {
                bail!("kpm control failed: {ret}");
            }
            println!("rc={ret}");
        }
        KpmOp::Run { name, args } => {
            let name_c = cstring(&name)?;
            let args_c = cstring(&args)?;
            let mut out = vec![0u8; OUTPUT_BUF_SIZE];
            let payload = uapi::ksu_kpm_control_out_cmd {
                args: args_c.as_ptr() as u64,
                out: out.as_mut_ptr() as u64,
                outlen: out.len() as u64,
            };
            let ret = kpm_io(
                uapi::SUKISU_KPM_CONTROL_OUT,
                name_c.as_ptr() as u64,
                &payload as *const _ as u64,
            )?;
            if ret == -libc::EOPNOTSUPP {
                let ret = kpm_io(
                    uapi::SUKISU_KPM_CONTROL,
                    name_c.as_ptr() as u64,
                    args_c.as_ptr() as u64,
                )?;
                if ret < 0 {
                    bail!("kpm run failed: {ret}");
                }
                println!("rc={ret}");
            } else {
                if ret < 0 {
                    bail!("kpm run failed: {ret}");
                }
                let end = out.iter().position(|&b| b == 0).unwrap_or(out.len());
                print!("{}", String::from_utf8_lossy(&out[..end]));
                println!("rc={ret}");
            }
        }
        KpmOp::Num => {
            let ret = kpm_io(uapi::SUKISU_KPM_NUM, 0, 0)?;
            ensure_ok("kpm num", ret)?;
            println!("{ret}");
        }
        KpmOp::Version => {
            let version = read_text(uapi::SUKISU_KPM_VERSION, TEXT_BUF_SIZE, "kpm version")?;
            println!("{}", version.trim());
        }
        KpmOp::Host => {
            let ret = kpm_io(uapi::SUKISU_KPM_HOST, 0, 0)?;
            match ret {
                1 => println!("boot"),
                2 => println!("module"),
                _ => {
                    let version = read_text(uapi::SUKISU_KPM_VERSION, TEXT_BUF_SIZE, "kpm version");
                    if version.is_ok() {
                        println!("unknown");
                    } else {
                        println!("none");
                    }
                }
            }
        }
    }
    Ok(())
}
