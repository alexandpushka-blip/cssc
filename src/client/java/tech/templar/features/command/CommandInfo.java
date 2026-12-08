package tech.templar.features.command;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
public @interface CommandInfo {
   String name();

   String help() default "У данной комманды отсутствует вспомогательная информация";
}
