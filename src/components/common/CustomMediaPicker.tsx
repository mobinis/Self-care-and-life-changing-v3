import React from 'react';
import { CustomIconField } from './CustomIconField';
import { CustomSoundField } from './CustomSoundField';
import { isCustomAudioRef } from '../../utils/mediaValidation';

interface CustomMediaPickerProps {
  currentIconUrl?: string;
  currentAudioUrl?: string;
  defaultIcon?: string;
  defaultSoundPreset?: string;
  defaultExpanded?: boolean;
  onSelectIcon?: (url: string) => void;
  onSelectAudio?: (url: string, name?: string) => void;
  showIconPicker?: boolean;
  showAudioPicker?: boolean;
}

export const CustomMediaPicker: React.FC<CustomMediaPickerProps> = ({
  currentIconUrl = '🎯',
  currentAudioUrl = 'zen_bell',
  defaultIcon = '🎯',
  defaultSoundPreset = 'zen_bell',
  defaultExpanded = false,
  onSelectIcon,
  onSelectAudio,
  showIconPicker = true,
  showAudioPicker = true
}) => {
  const audioIsCustomRef = isCustomAudioRef(currentAudioUrl);

  return (
    <div className="flex flex-col gap-3">
      {showIconPicker && (
        <CustomIconField
          value={currentIconUrl}
          defaultIcon={defaultIcon}
          label="Custom Icon / Logo"
          collapsible={true}
          defaultExpanded={defaultExpanded}
          onChange={(nextIcon) => {
            if (onSelectIcon) onSelectIcon(nextIcon);
          }}
        />
      )}

      {showAudioPicker && (
        <CustomSoundField
          soundPreset={audioIsCustomRef ? defaultSoundPreset : currentAudioUrl || defaultSoundPreset}
          customAudioUrl={audioIsCustomRef ? currentAudioUrl : undefined}
          defaultPreset={defaultSoundPreset}
          label="Alarm Sound / Tone"
          collapsible={true}
          defaultExpanded={defaultExpanded}
          onChange={({ soundPreset, customAudioUrl, fileName }) => {
            if (onSelectAudio) {
              if (customAudioUrl) {
                onSelectAudio(customAudioUrl, fileName);
              } else {
                onSelectAudio(soundPreset || defaultSoundPreset, fileName);
              }
            }
          }}
        />
      )}
    </div>
  );
};
