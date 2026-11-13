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
}

/**
 * Renders an entity icon seamlessly whether it is an emoji character,
 * a data:image/http URL, or an IndexedDB-backed media:// reference.
 */
export const EntityIcon: React.FC<EntityIconProps> = ({
  icon,
  alt = 'Icon',
  className,
  emojiClassName,
  sizeClass,
  textClass,
  fallback = '🎯'
}) => {
  const resolvedImgClass = className || sizeClass || 'w-6 h-6 rounded-lg object-cover';
  const resolvedEmojiClass = emojiClassName || textClass || 'text-xl leading-none';
  const target = icon || fallback;
  const [resolvedUrl, setResolvedUrl] = useState<string | null>(() => {
    if (!isMediaRef(target)) return null;
    return getCachedMediaAssetSync(target)?.dataUri || null;
  });

  useEffect(() => {
    let active = true;
    if (!isMediaRef(target)) {
      setResolvedUrl(null);
      return;
    }

    const syncHit = getCachedMediaAssetSync(target);
    if (syncHit?.dataUri) {
      setResolvedUrl(syncHit.dataUri);
      return;
    }

    getMediaAsset(target).then(asset => {
      if (active) {
        setResolvedUrl(asset?.dataUri || null);
      }
    });

    return () => {
      active = false;
    };
  }, [target]);

  if (target.startsWith('data:image') || target.startsWith('http://') || target.startsWith('https://') || target.startsWith('/')) {
    return <img src={target} alt={alt} className={resolvedImgClass} />;
  }

  if (isMediaRef(target)) {
    if (resolvedUrl) {
      return <img src={resolvedUrl} alt={alt} className={resolvedImgClass} />;
    }
    return <span className={resolvedEmojiClass}>{fallback}</span>;
  }

  return <span className={resolvedEmojiClass}>{target}</span>;
};
