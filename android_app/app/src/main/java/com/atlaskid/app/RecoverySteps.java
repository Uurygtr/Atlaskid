package com.atlaskid.app;

import java.util.ArrayList;
import java.util.List;

/** Run every independent recovery action and report partial failures together. */
final class RecoverySteps {
 private final List<String> failures = new ArrayList<>();

 void attempt(String name, Runnable action) {
  try { action.run(); }
  catch (Exception e) { failures.add(name + ": " + e.getClass().getSimpleName()); }
 }

 void requireSuccess() {
  if (!failures.isEmpty())
   throw new IllegalStateException("Kurtarma tamamlanamadı: " + String.join(", ", failures));
 }
}
