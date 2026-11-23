import React, { useEffect, useState } from 'react';
import { Target } from 'lucide-react';
import { getCachedMediaAssetSync, getMediaAsset, isMediaRef } from '../../services/mediaStore';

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

/**
 * Renders an entity icon whether it is a user-saved emoji character,
 * a data:image/http URL, or an IndexedDB-backed media:// reference.
 * Uses a monochrome Lucide outline icon when missing or set to the default marker.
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

  const renderFallback = (isMediaFallback: boolean) => {
    if (fallback === '🎯') {
      return (
        <span
          className="inline-flex items-center justify-center text-[var(--text-2)]"
          aria-label={alt}
          data-media-fallback={isMediaFallback ? 'true' : undefined}
          title={isMediaFallback ? 'Custom image unavailable on this device — showing default icon' : undefined}
        >
          <Target className="w-4 h-4 stroke-[1.75]" />
        </span>
      );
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

  if (!icon || target === '🎯') {
    return renderFallback(false);
  }

  return (
    <span className={resolvedEmojiClass} aria-label={alt}>
      {target}
    </span>
  );
};
