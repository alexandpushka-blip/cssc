package com.ferra13671.cometrenderer.utils;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED)
public interface Bindable {
   void bind();

   void unbind();
}
