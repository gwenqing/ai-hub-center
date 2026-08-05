import { makeProfile } from './make-profile'

// OpenClaw loads workspace-local skills from <workspace>/skills. The
// ~/.openclaw/skills directory is the shared managed (user-level) root, not a
// project root.
export const openclawProfile = makeProfile('openclaw', 'OpenClaw', 'skills', '.openclaw/skills')
