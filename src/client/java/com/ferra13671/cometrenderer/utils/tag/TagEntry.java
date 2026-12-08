package com.ferra13671.cometrenderer.utils.tag;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED)
public interface TagEntry<T> {
   Tag<T> getTag();

   T getValue();

   void setValue(T var1);
}
