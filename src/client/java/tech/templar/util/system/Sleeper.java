package tech.templar.util.system;

@FunctionalInterface
public interface Sleeper {
   void sleep(long time) throws InterruptedException;
}
