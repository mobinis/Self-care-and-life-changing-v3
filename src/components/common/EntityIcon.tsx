import React, { useEffect, useState } from 'react';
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
 * Renders an entity icon seamlessly whether it is an emoji character,
 * a data:image/http URL, or an IndexedDB-backed media:// reference.
 * Gracefully degrades to `fallback` if a media:// reference is unavailable.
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
      .then((asset) => {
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
    return (
      <span
        className={resolvedEmojiClass}
        aria-label={alt}
        data-media-fallback={missingMedia || imageLoadFailed ? 'true' : undefined}
        title={missingMedia || imageLoadFailed ? 'Custom image unavailable on this device — showing default icon' : undefined}
      >
        {fallback}
      </span>
    );
  }

  if (imageLoadFailed) {
    return (
      <span className={resolvedEmojiClass} aria-label={alt} data-media-fallback="true">
        {fallback}
      </span>
    );
  }

  return (
    <span className={resolvedEmojiClass} aria-label={alt}>
      {target}
    </span>
  );
};
