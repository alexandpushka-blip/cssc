package tech.templar.util.system;

import com.sun.jna.platform.win32.BaseTSD.ULONG_PTR;
import com.sun.jna.platform.win32.WinNT.GROUP_AFFINITY;
import com.sun.jna.platform.win32.WinNT.HANDLE;
import com.sun.jna.win32.StdCallLibrary;

public interface ProcessorGroupNative extends StdCallLibrary {
   short GetActiveProcessorGroupCount();

   boolean GetThreadGroupAffinity(HANDLE hANDLE, GROUP_AFFINITY gROUP_AFFINITY);

   ULONG_PTR SetThreadAffinityMask(HANDLE localHANDLE, ULONG_PTR uLONG_PTR);
}
