package com.stillfocus.core
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
class WindowEvidenceRegressionTest {
 @Test fun inactiveLargeSystemWindowCannotSuspendBlocking() {
  assertFalse(WindowEvidencePolicy.suspendsOverlay(true,false,false,false,true,1f))
  assertFalse(WindowEvidencePolicy.suspendsOverlay(true,false,true,false,true,1f))
  assertFalse(WindowEvidencePolicy.suspendsOverlay(true,true,true,true,false,1f))
  assertFalse(WindowEvidencePolicy.suspendsOverlay(true,true,true,true,true,.1f))
  assertTrue(WindowEvidencePolicy.suspendsOverlay(true,true,false,false,true,.8f))
  assertTrue(WindowEvidencePolicy.suspendsOverlay(true,false,true,true,true,.8f))
 }
 @Test fun speculativeOwnActivityAndImeCannotRemoveAttachedBlock() {
  val c=OverlayLifecycleController()
  c.onOverlayAttached(OverlayRestrictionKey("blocked.app",BlockAction.BLOCK_FULL,"timed_app_block",null,false,true,"en"),"15 min")
  val obs=OverlayObservation(true,true,"own.app",true,"own.app",null,ObservedWindowType.OWN_ACCESSIBILITY_OVERLAY)
  repeat(100) {
   assertEquals(OverlayResolution.HoldTransient("blocked.app"),c.resolveObservation(obs))
   assertEquals(OverlayResolution.HoldTransient("blocked.app"),c.resolveObservation(obs.copy(topApplicationPkg="own.app",topApplicationConfirmed=false)))
   assertEquals(OverlayResolution.HoldTransient("blocked.app"),c.resolveObservation(obs.copy(topApplicationPkg="allowed.app",topApplicationConfirmed=false,focusedWindowType=ObservedWindowType.INPUT_METHOD)))
  }
  assertEquals(OverlayResolution.HideOwnActivity,c.resolveObservation(obs.copy(topApplicationPkg="own.app",focusedWindowType=ObservedWindowType.APPLICATION)))
  assertEquals(OverlayResolution.EvaluateApp("allowed.app"),c.resolveObservation(obs.copy(topApplicationPkg="allowed.app",ownActivityResumed=false)))
 }
 @Test fun selectedFeedCannotInheritApprovalFromLingeringWatchContainer() {
  val ids=setOf("yt_nav_home_selected","watch_panel","owner_text")
  assertEquals(YouTubeScreenState.HOME_FEED,YouTubeAccessibilityRegistry.classifyYouTubeScreen(ids))
  val approved=listOf(YouTubeStudyItem(1,YouTubeRuleKind.CHANNEL,"@khanacademy","Khan Academy"))
  assertEquals("youtube_home_blocked",YouTubeAccessibilityRegistry.evaluateYouTubeScreenStructured(ids,"Khan Academy","Khan Academy","Calculus",approved,true,true))
 }
}
