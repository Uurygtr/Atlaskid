package com.atlaskid.app;
/** Device-policy/UI boundary, testable without Android or a tablet transport. */
public final class SessionPresentation {
 public interface Driver {
  void applyPolicy(boolean locked);
  void showHome();
  void showKiosk();
 }
 public static void apply(String state,Driver driver){
  boolean active="CHILD_ACTIVE".equals(state);
  driver.applyPolicy(!active);
  if(active)driver.showHome();else driver.showKiosk();
 }
}
