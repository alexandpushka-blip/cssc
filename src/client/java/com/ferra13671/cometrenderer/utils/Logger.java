package com.ferra13671.cometrenderer.utils;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.STABLE, since = "2.0")
public interface Logger {
   void log(String var1);

   void warn(String var1);

   void error(String var1);
}
