package io.github.raghavsatyadev.releasedeck.platform

import com.sun.jna.platform.win32.Kernel32
import com.sun.jna.platform.win32.Shell32
import com.sun.jna.platform.win32.ShellAPI
import com.sun.jna.platform.win32.WinBase
import com.sun.jna.platform.win32.WinError
import com.sun.jna.platform.win32.WinUser
import com.sun.jna.ptr.IntByReference
import java.io.File

/** Runs a downloaded `.msi` or `.exe` and waits until it ends. Windows asks for admin rights itself. */
class WindowsInstaller {
  /** Null when the installer reported success. */
  fun run(file: File, arguments: String): InstallResult? {
    val msi = file.extension.equals("msi", ignoreCase = true)
    val code =
      if (msi) launch("msiexec.exe", "/i \"${file.absolutePath}\" /passive /norestart $arguments".trim())
      else launch(file.absolutePath, arguments)
    return when (code) {
      0 -> null
      Launch.CANCELLED,
      1602 -> InstallResult.Cancelled
      Launch.NOT_STARTED -> InstallResult.Failed("Windows could not start the installer")
      3010,
      1641 -> InstallResult.RestartNeeded
      1618 -> InstallResult.Failed("Another installation is running. Try again when it is done")
      1638 -> InstallResult.Failed("Another version is installed already, and this installer cannot replace it")
      1625 -> InstallResult.Failed("A Windows policy blocks this installer")
      else -> InstallResult.Failed("The installer was closed or stopped with code $code")
    }
  }

  private object Launch {
    const val CANCELLED = -10_001
    const val NOT_STARTED = -10_002
  }

  private fun launch(program: String, arguments: String): Int {
    val info =
      ShellAPI.SHELLEXECUTEINFO().apply {
        lpFile = program
        lpParameters = arguments.ifBlank { null }
        nShow = WinUser.SW_SHOWNORMAL
        fMask = Shell32.SEE_MASK_NOCLOSEPROCESS or SEE_MASK_NOASYNC
      }
    if (!Shell32.INSTANCE.ShellExecuteEx(info)) {
      val error = Kernel32.INSTANCE.GetLastError()
      return if (error == WinError.ERROR_CANCELLED) Launch.CANCELLED else Launch.NOT_STARTED
    }
    // No process handle: Windows gave the file to a program that was already running.
    val process = info.hProcess ?: return 0
    try {
      Kernel32.INSTANCE.WaitForSingleObject(process, WinBase.INFINITE)
      val code = IntByReference()
      return if (Kernel32.INSTANCE.GetExitCodeProcess(process, code)) code.value else 0
    } finally {
      Kernel32.INSTANCE.CloseHandle(process)
    }
  }

  private companion object {
    const val SEE_MASK_NOASYNC = 0x00000100
  }
}
