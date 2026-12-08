package com.ferra13671.cometrenderer.utils.tag;

import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL)
public class ImmutableTagEntry<T> extends DefaultTagEntry<T> {
   public ImmutableTagEntry(Tag<T> tag, T value) {
      super(tag, value);
   }

   @Override
   public void setValue(T value) {
      throw new UnsupportedOperationException("Unable to change value for ImmutableTagEntry");
   }
}
