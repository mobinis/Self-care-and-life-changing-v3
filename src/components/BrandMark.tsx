import React from 'react';
import {
  Activity,
  BookOpen,
  Compass,
  Flame,
  Heart,
  Moon,
} from 'lucide-react';
import { canonicalCategoryKey, categoryMeta } from '../engines/almanacCalendar';

/**
 * Handcrafted stacked-stone Cairn mark — three softly balanced river pebbles
 * topped by a warm ember horizon dot.
 */
export const CairnLogoMark: React.FC<{ className?: string }> = ({ className = 'h-6 w-6' }) => (
  <svg
    viewBox="0 0 28 28"
    fill="none"
    aria-hidden="true"
    className={`shrink-0 ${className}`}
  >
    {/* Bottom river stone */}
    <rect x="4" y="18.5" width="20" height="6" rx="3" fill="var(--text)" opacity="0.92" />
    {/* Middle river stone */}
    <rect x="7" y="12" width="14" height="5.5" rx="2.75" fill="var(--cat-body)" opacity="0.88" />
    {/* Top pebble */}
    <rect x="10" y="6.2" width="8" height="4.8" rx="2.4" fill="var(--ember)" />
    {/* Tiny sunrise glint */}
    <circle cx="14" cy="3.1" r="1.4" fill="var(--ember)" opacity="0.55" />
  </svg>
);

export const CategoryGlyph: React.FC<{ category: string; className?: string }> = ({
  category,
  className = 'h-4 w-4',
}) => {
  switch (canonicalCategoryKey(category)) {
    case 'deep-work':
      return <Flame className={className} />;
    case 'health':
      return <Activity className={className} />;
    case 'learning':
      return <BookOpen className={className} />;
    case 'relationships':
      return <Heart className={className} />;
    case 'rest':
      return <Moon className={className} />;
    case 'systems':
    default:
      return <Compass className={className} />;
  }
};

export const CategoryIconTile: React.FC<{
  category: string;
  size?: 'sm' | 'md';
  children?: React.ReactNode;
}> = ({ category, size = 'md', children }) => {
  const cat = categoryMeta(category);
  const dim = size === 'sm' ? 'h-8 w-8 rounded-lg' : 'h-9 w-9 rounded-xl';
  return (
    <span
      className={`flex shrink-0 items-center justify-center border ${dim}`}
      style={{
        backgroundColor: cat.softVar,
        borderColor: cat.borderVar,
        color: cat.colorVar,
      }}
      aria-hidden={!children}
    >
      {children ?? <CategoryGlyph category={category} className={size === 'sm' ? 'h-3.5 w-3.5' : 'h-4 w-4'} />}
    </span>
  );
};
