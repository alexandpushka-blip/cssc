package com.ferra13671.cometrenderer.utils;

import com.ferra13671.cometrenderer.utils.compile.CompileResult;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL)
public interface Compilable {
   CompileResult getCompileResult();
}
