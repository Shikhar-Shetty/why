A completely custom Jetpack Compose design system for **Why**, inspired by Linear's minimalism and Nothing OS's monochromatic aesthetic.

### Design direction
- Matte black and off-white colour palette.
- Minimal, sophisticated and typography-focused.
- Subtle borders and separators.
- Generous whitespace and consistent spacing.
- Clean typography with strong visual hierarchy.
- Smooth, restrained animations and transitions.
- Minimal rounded corners; avoid excessive card-based layouts.
- Custom buttons, text fields, dialogs and navigation components.
- No gradient coloring. 

### Confirmed Design Decisions
- **Typography:** System sans-serif and monospace families for the initial setup (zero bundled font bloat; centralized in `WhyTypography` tokens so custom fonts can be swapped in cleanly later).
- **Theme default:** Dark theme by default, with live light/dark theme toggle support.
- **Starter showcase:** Minimal Home screen with a Design System preview section and dark/light toggle, wired to a Room + Hilt starter entity.

### Implementation
- Create reusable Compose components.
- Define centralised colour, typography, spacing and shape tokens.
- Support dark and light themes.
- Avoid Material 3 default styling and components wherever possible.
- Maintain accessibility and responsive layouts.

**Important:** Do not copy either product's interface. Use them as visual inspiration and establish a distinctive identity for Why.
