package com.ferra13671.cometrenderer.utils.tag;

import java.util.HashMap;
import java.util.Optional;
import java.util.function.Consumer;
import org.apiguardian.api.API;
import org.apiguardian.api.API.Status;

@API(status = Status.MAINTAINED, since = "1.9")
public class Registry {
   private final HashMap<Tag<?>, TagEntry<?>> tagMap = new HashMap<>();

   public Registry() {
   }

   public Registry(Registry instance) {
      instance.forEach(this::set);
   }

   public <T> void set(Tag<T> tag, T value) {
      this.set(new DefaultTagEntry<>(tag, value));
   }

   public <T> void setImmutable(Tag<T> tag, T value) {
      this.set(new ImmutableTagEntry<>(tag, value));
   }

   @API(status = Status.INTERNAL)
   public <T> void set(TagEntry<T> entry) {
      if (this.contains(entry.getTag()) && this.get(entry.getTag()).orElseThrow() instanceof ImmutableTagEntry) {
         throw new UnsupportedOperationException("Unable to change value for ImmutableTagEntry");
      }

      this.tagMap.put(entry.getTag(), entry);
   }

   public boolean contains(Tag<?> tag) {
      return this.tagMap.containsKey(tag);
   }

   public <T> Optional<TagEntry<T>> getEntry(Tag<T> tag) {
      return Optional.ofNullable((TagEntry<T>)this.tagMap.get(tag));
   }

   public <T> Optional<T> get(Tag<T> tag) {
      TagEntry<T> entry = this.getEntry(tag).orElse(null);
      return Optional.ofNullable(entry == null ? null : entry.getValue());
   }

   public <T> T computeIfAbsent(Tag<T> tag, T value, boolean immutable) {
      TagEntry<T> tagEntry = (TagEntry<T>)this.tagMap.get(tag);
      if (tagEntry == null) {
         tagEntry = immutable ? new ImmutableTagEntry<>(tag, value) : new DefaultTagEntry<>(tag, value);
         this.set(tagEntry);
      }

      return tagEntry.getValue();
   }

   @API(status = Status.INTERNAL)
   public void forEach(Consumer<TagEntry<?>> consumer) {
      this.tagMap.values().forEach(consumer);
   }

   public void forEachTags(Consumer<Tag<?>> consumer) {
      this.tagMap.keySet().forEach(consumer);
   }
}
