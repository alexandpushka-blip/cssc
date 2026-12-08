package com.ferra13671.cometrenderer.exceptions;

import com.ferra13671.cometrenderer.CometRenderer;
import java.util.HashMap;
import java.util.function.Consumer;
import lombok.Generated;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.EXPERIMENTAL, since = "2.5")
public class ExceptionManager {
   private final HashMap<Class<? extends CometException>, ExceptionAction> actionHashMap = new HashMap<>();
   private ExceptionAction defaultAction = ExceptionAction.Log;
   private Consumer<CometException> onThrowException = exception -> {
      throw exception;
   };
   private Consumer<CometException> onLogException = exception -> CometRenderer.getLogger()
      .error(String.format("CometRenderer error occurred: class='%s' message='%s'", exception.getClass().getName(), exception.getMessage()));

   public void manageException(CometException exception) {
      switch ((ExceptionAction)this.actionHashMap.computeIfAbsent((Class<? extends CometException>)exception.getClass(), clazz -> this.defaultAction)) {
         case Throw:
            this.onThrowException.accept(exception);
            break;
         case Log:
            this.onLogException.accept(exception);
      }
   }

   public void setExceptionAction(Class<? extends CometException> clazz, ExceptionAction exceptionAction) {
      this.actionHashMap.put(clazz, exceptionAction);
   }

   @Generated
   public ExceptionAction getDefaultAction() {
      return this.defaultAction;
   }

   @Generated
   public void setDefaultAction(ExceptionAction defaultAction) {
      this.defaultAction = defaultAction;
   }

   @Generated
   public Consumer<CometException> getOnThrowException() {
      return this.onThrowException;
   }

   @Generated
   public void setOnThrowException(Consumer<CometException> onThrowException) {
      this.onThrowException = onThrowException;
   }

   @Generated
   public Consumer<CometException> getOnLogException() {
      return this.onLogException;
   }

   @Generated
   public void setOnLogException(Consumer<CometException> onLogException) {
      this.onLogException = onLogException;
   }
}
