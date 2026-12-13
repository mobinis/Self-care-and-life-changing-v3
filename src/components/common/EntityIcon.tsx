import React, { useEffect, useState } from 'react';
import {
  Activity,
  Apple,
  BookOpen,
  Brain,
  Briefcase,
  CheckCircle2,
  Coins,
  Compass,
  Droplets,
  Dumbbell,
  Flame,
  Footprints,
  Gem,
  Globe,
  GraduationCap,
  Heart,
  Home,
  Lightbulb,
  MessageSquare,
  Moon,
  Palette,
  PenLine,
  Scale,
  Shield,
  Sparkles,
  Sprout,
  Star,
  Target,
  Timer,
  Users,
  Video,
  Waves,
  Wrench,
} from 'lucide-react';
import { getCachedMediaAssetSync, getMediaAsset, isMediaRef } from '../../services/mediaStore';
import {
  resolveEntityVectorIconName,
  type EntityVectorIconName,
} from '../../utils/entityIconResolver';

interface EntityIconProps {
  icon?: string | null;
  alt?: string;
  className?: string;
  emojiClassName?: string;
  sizeClass?: string;
  textClass?: string;
  fallback?: string;
  onFallbackStateChange?: (isMissingFallback: boolean) => void;
}

const VECTOR_ICON_MAP: Record<EntityVectorIconName, React.ComponentType<{ className?: string }>> = {
  sparkles: Sparkles,
  dumbbell: Dumbbell,
  activity: Activity,
  apple: Apple,
  moon: Moon,
  footprints: Footprints,
  book_open: BookOpen,
  brain: Brain,
  sprout: Sprout,
  flame: Flame,
  scale: Scale,
  lightbulb: Lightbulb,
  compass: Compass,
  heart: Heart,
  message_square: MessageSquare,
  timer: Timer,
  target: Target,
  briefcase: Briefcase,
  coins: Coins,
  users: Users,
  home: Home,
  palette: Palette,
  wrench: Wrench,
  gem: Gem,
  graduation_cap: GraduationCap,
  waves: Waves,
  droplets: Droplets,
  pen_line: PenLine,
  shield: Shield,
  check_circle: CheckCircle2,
  star: Star,
  video: Video,
  globe: Globe,
};

/**
 * Renders an entity icon whether it is a custom uploaded data:image/http/media:// asset
 * or an icon key / legacy emoji mapped cleanly to crisp Lucide monochrome vector icons.
 */
export const EntityIcon: React.FC<EntityIconProps> = ({
  icon,
  alt = 'Icon',
  className,
  emojiClassName,
  sizeClass,
  textClass,
  fallback = '🎯',
  onFallbackStateChange
}) => {
  const resolvedImgClass = className || sizeClass || 'w-6 h-6 rounded-lg object-cover';
  const resolvedEmojiClass = emojiClassName || textClass || 'text-xl leading-none';
  const target = icon || fallback;

  const [resolvedUrl, setResolvedUrl] = useState<string | null>(() => {
    if (!isMediaRef(target)) return null;
    return getCachedMediaAssetSync(target)?.dataUri || null;
  });
  const [imageLoadFailed, setImageLoadFailed] = useState<boolean>(false);
  const [missingMedia, setMissingMedia] = useState<boolean>(false);

  useEffect(() => {
    let active = true;
    setImageLoadFailed(false);

    if (!isMediaRef(target)) {
      setResolvedUrl(null);
      setMissingMedia(false);
      onFallbackStateChange?.(false);
      return;
    }

    const syncHit = getCachedMediaAssetSync(target);
    if (syncHit?.dataUri) {
      setResolvedUrl(syncHit.dataUri);
      setMissingMedia(false);
      onFallbackStateChange?.(false);
      return;
    }

    getMediaAsset(target)
      .then(asset => {
        if (!active) return;
        if (asset?.dataUri) {
          setResolvedUrl(asset.dataUri);
          setMissingMedia(false);
          onFallbackStateChange?.(false);
        } else {
          setResolvedUrl(null);
          setMissingMedia(true);
          onFallbackStateChange?.(true);
        }
      })
      .catch(() => {
        if (!active) return;
        setResolvedUrl(null);
        setMissingMedia(true);
        onFallbackStateChange?.(true);
      });

    return () => {
      active = false;
    };
  }, [target, onFallbackStateChange]);

  const renderVectorIcon = (
    vectorName: EntityVectorIconName,
    isMediaFallback: boolean
  ) => {
    const VectorIcon = VECTOR_ICON_MAP[vectorName] || Target;
    return (
      <span
        className="inline-flex items-center justify-center text-[var(--text-2)]"
        aria-label={alt}
        data-vector-icon={vectorName}
        data-media-fallback={isMediaFallback ? 'true' : undefined}
        title={isMediaFallback ? 'Custom image unavailable on this device — showing default icon' : undefined}
      >
        <VectorIcon className="w-4 h-4 stroke-[1.75]" />
      </span>
    );
  };

  const renderFallback = (isMediaFallback: boolean) => {
    const fallbackVector = resolveEntityVectorIconName(fallback);
    if (fallbackVector) {
      return renderVectorIcon(fallbackVector, isMediaFallback);
    }

    return (
      <span
        className={resolvedEmojiClass}
        aria-label={alt}
        data-media-fallback={isMediaFallback ? 'true' : undefined}
        title={isMediaFallback ? 'Custom image unavailable on this device — showing default icon' : undefined}
      >
        {fallback}
      </span>
    );
  };

  const isDirectImage =
    target.startsWith('data:image') ||
    target.startsWith('blob:') ||
    target.startsWith('http://') ||
    target.startsWith('https://') ||
    target.startsWith('/');

  if (isDirectImage && !imageLoadFailed) {
    return (
      <img
        src={target}
        alt={alt}
        className={resolvedImgClass}
        onError={() => setImageLoadFailed(true)}
      />
    );
  }

  if (isMediaRef(target)) {
    if (resolvedUrl && !imageLoadFailed) {
      return (
        <img
          src={resolvedUrl}
          alt={alt}
          className={resolvedImgClass}
          onError={() => {
            setImageLoadFailed(true);
            setMissingMedia(true);
            onFallbackStateChange?.(true);
          }}
        />
      );
    }
    return renderFallback(missingMedia || imageLoadFailed);
  }

  if (imageLoadFailed) {
    return renderFallback(true);
  }

  const vectorName = resolveEntityVectorIconName(target);
  if (vectorName) {
    return renderVectorIcon(vectorName, false);
  }

  if (!icon || target === '🎯') {
    return renderFallback(false);
  }

  return (
    <span className={resolvedEmojiClass} aria-label={alt}>
      {target}
    </span>
  );
};
