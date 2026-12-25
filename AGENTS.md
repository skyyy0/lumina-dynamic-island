# AGENTS.md — Design Engineering & Skill Orchestration

## Visual Identity
- **Product**: Lumina — iOS 26 Liquid Glass Dynamic Island for Android
- **Aesthetic**: Obsidian Liquid Glass (Dark) & Frosted Crystal (Light)
- **Typography**: Plus Jakarta Sans (display/UI) + JetBrains Mono (tabular calibration metrics & timers)
- **Motion System**: Physics-based springs modeled on iOS Dynamic Island morphing (damping `0.68f`–`0.78f`, stiffness `360f`–`480f`, interruptible layout bounds, zero linear jumps).

## Design Reference Library
Use selectively before major UI/redesign work (do not open all at once; extract patterns, never copy raw designs):
- Visual Styles: https://styles.refero.design/
- Animation & Components: https://reactbits.dev/
- 3D & Scroll: https://scrolltide.co/
- Landing Pages: https://landingfolio.com/
- Navigation: https://navbar.gallery/

## Workflow Orchestration
1. Clarify product goal and user requirements.
2. Explore at least 3 distinct visual directions before committing to major UI.
3. Consult references selectively only when exploring concepts.
4. Establish design tokens (`Color.kt`, `Type.kt`, `Theme.kt`, `LiquidGlass.kt`).
5. Implement real system integrations first (WindowManager overlay, NotificationListenerService, MediaSessionManager, DataStore, ForegroundService).
6. Audit and refine visual hierarchy ("unslop"), motion choreography, accessibility (48dp touch targets, content descriptions), and responsiveness.
7. Verify compilation cleanly before finishing.

## Environment Notes
This project runs in a cloud Android build environment where external GitHub skill repositories cannot be installed into the read-only system `/skills` directory via CLI. Built-in system skills (`design-guidelines`, `android-typography`, `app-icon-generation`, `image-generation`, `play-policy`) are active alongside the design engineering principles documented above.
