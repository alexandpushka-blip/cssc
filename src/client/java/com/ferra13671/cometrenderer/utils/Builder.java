package com.ferra13671.cometrenderer.utils;

import com.ferra13671.cometrenderer.CometRenderer;
import com.ferra13671.cometrenderer.exceptions.impl.IllegalBuilderArgumentException;
import com.ferra13671.cometrenderer.utils.tag.Registry;
import com.ferra13671.cometrenderer.utils.tag.Tag;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.INTERNAL)
public abstract class Builder<T> {
   protected final String builderName;

   @API(status = Status.MAINTAINED)
   public abstract T build();

   protected void assertNotNull(Object value, String valueName) {
      if (value == null) {
         this.manageIllegalArgument(String.format("Missing %s in %s builder.", valueName, this.builderName));
      }
   }

   protected void assertNotNull(Registry registry, Tag<?> tag) {
      if (!registry.contains(tag)) {
         this.manageIllegalArgument(String.format("Missing %s in %s builder.", tag.id(), this.builderName));
      }
   }

   protected void manageIllegalArgument(String message) {
      CometRenderer.getExceptionManager().manageException(new IllegalBuilderArgumentException(this.builderName, message));
   }

   @Generated
   public Builder(String builderName) {
      this.builderName = builderName;
   }
}
