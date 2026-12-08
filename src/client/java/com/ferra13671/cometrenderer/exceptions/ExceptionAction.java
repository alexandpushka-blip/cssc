package com.ferra13671.cometrenderer.exceptions;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "2.5")
public enum ExceptionAction {
   Throw,
   Log,
   Ignore;
}
