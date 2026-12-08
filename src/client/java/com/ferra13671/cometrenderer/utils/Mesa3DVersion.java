package com.ferra13671.cometrenderer.utils;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.9")
public record Mesa3DVersion(String version) {
   public static final Mesa3DVersion NONE = new Mesa3DVersion("-1");

   public static Mesa3DVersion fromString(String version, String vendor) {
      return !"Mesa".contains(vendor) ? NONE : new Mesa3DVersion(version.substring(version.lastIndexOf("Mesa")).replace("Mesa ", ""));
   }
}
