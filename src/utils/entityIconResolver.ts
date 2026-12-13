export type EntityVectorIconName =
  | 'sparkles'
  | 'dumbbell'
  | 'activity'
  | 'apple'
  | 'moon'
  | 'footprints'
  | 'book_open'
  | 'brain'
  | 'sprout'
  | 'flame'
  | 'scale'
  | 'lightbulb'
  | 'compass'
  | 'heart'
  | 'message_square'
  | 'timer'
  | 'target'
  | 'briefcase'
  | 'coins'
  | 'users'
  | 'home'
  | 'palette'
  | 'wrench'
  | 'gem'
  | 'graduation_cap'
  | 'waves'
  | 'droplets'
  | 'pen_line'
  | 'shield'
  | 'check_circle'
  | 'star'
  | 'video'
  | 'globe';

const EMOJI_AND_KEY_TO_VECTOR: Record<string, EntityVectorIconName> = {
  '✨': 'sparkles',
  '🌟': 'star',
  '⭐': 'star',
  '💫': 'sparkles',
  '💪': 'dumbbell',
  '🏋️': 'dumbbell',
  '🏋': 'dumbbell',
  '🤸': 'activity',
  '🧍': 'activity',
  '🧘': 'waves',
  '🫁': 'waves',
  '🌊': 'waves',
  '🥗': 'apple',
  '🍎': 'apple',
  '🥦': 'apple',
  '🍽️': 'apple',
  '🌙': 'moon',
  '😴': 'moon',
  '🛏️': 'moon',
  '🏃': 'footprints',
  '🚶': 'footprints',
  '🥾': 'footprints',
  '📖': 'book_open',
  '📚': 'book_open',
  '📘': 'book_open',
  '📙': 'book_open',
  '📗': 'book_open',
  '📕': 'book_open',
  '📓': 'book_open',
  '🧠': 'brain',
  '🌱': 'sprout',
  '🌿': 'sprout',
  '🪴': 'sprout',
  '🌳': 'sprout',
  '🔥': 'flame',
  '⚡': 'flame',
  '⚖️': 'scale',
  '⚖': 'scale',
  '💡': 'lightbulb',
  '🧭': 'compass',
  '🗺️': 'compass',
  '❤️': 'heart',
  '❤': 'heart',
  '💗': 'heart',
  '🫶': 'heart',
  '💬': 'message_square',
  '🗣️': 'message_square',
  '⏱️': 'timer',
  '⏳': 'timer',
  '⏰': 'timer',
  '🎯': 'target',
  '💼': 'briefcase',
  '💻': 'briefcase',
  '💰': 'coins',
  '🪙': 'coins',
  '💵': 'coins',
  '🤝': 'users',
  '👥': 'users',
  '🏠': 'home',
  '🏡': 'home',
  '🎨': 'palette',
  '🛠️': 'wrench',
  '🛠': 'wrench',
  '🔧': 'wrench',
  '⚙️': 'wrench',
  '⚙': 'wrench',
  '💎': 'gem',
  '🎓': 'graduation_cap',
  '💧': 'droplets',
  '🚰': 'droplets',
  '✍️': 'pen_line',
  '✍': 'pen_line',
  '📝': 'pen_line',
  '🛡️': 'shield',
  '🛡': 'shield',
  '✅': 'check_circle',
  '🎥': 'video',
  '🎬': 'video',
  '📹': 'video',
  '🌍': 'globe',
  '🌐': 'globe',
  compass: 'compass',
  book: 'book_open',
  video: 'video',
  scale: 'scale',
  sparkles: 'sparkles',
  dumbbell: 'dumbbell',
  brain: 'brain',
  flame: 'flame',
  target: 'target',
  sprout: 'sprout',
  heart: 'heart',
  droplets: 'droplets',
  moon: 'moon',
  apple: 'apple',
  globe: 'globe',
};

export function resolveEntityVectorIconName(rawIcon?: string | null): EntityVectorIconName | null {
  if (!rawIcon) return null;
  const trimmed = rawIcon.trim();
  if (!trimmed) return null;
  if (EMOJI_AND_KEY_TO_VECTOR[trimmed]) {
    return EMOJI_AND_KEY_TO_VECTOR[trimmed];
  }
  const lower = trimmed.toLowerCase();
  if (EMOJI_AND_KEY_TO_VECTOR[lower]) {
    return EMOJI_AND_KEY_TO_VECTOR[lower];
  }
  // Handle single or multi-codepoint emoji/symbol fallback cleanly without leaking raw emoji boxes
  const isCustomMediaOrUrl =
    trimmed.startsWith('data:image') ||
    trimmed.startsWith('blob:') ||
    trimmed.startsWith('http://') ||
    trimmed.startsWith('https://') ||
    trimmed.startsWith('/') ||
    trimmed.startsWith('media://');
  if (isCustomMediaOrUrl) {
    return null;
  }
  if (/[\u{1F300}-\u{1FAFF}\u{2600}-\u{27BF}]/u.test(trimmed)) {
    return 'sparkles';
  }
  return null;
}
