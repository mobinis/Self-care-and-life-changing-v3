import React, { useState } from 'react';
import { useApp } from '../../context/AppContext';
import { SharedTag } from '../../types';
import { Tag, Plus, Check, Trash2, X, Palette } from 'lucide-react';

interface UniversalTagPickerProps {
  selectedTagIds: string[];
  onChange: (tagIds: string[]) => void;
  maxSelection?: number;
  allowCreate?: boolean;
  filterCategory?: string;
  className?: string;
}

const COLOR_PALETTE = [
  '#87A96B', // Sage Green
  '#10B981', // Emerald
  '#06B6D4', // Cyan
  '#3B82F6', // Blue
  '#8B5CF6', // Purple
  '#EC4899', // Pink
  '#F59E0B', // Amber
  '#EF4444', // Red
  '#64748B', // Slate
];

export const UniversalTagPicker: React.FC<UniversalTagPickerProps> = ({
  selectedTagIds = [],
  onChange,
  maxSelection,
  allowCreate = true,
  filterCategory,
  className = ''
}) => {
  const { state, addUniversalTag, deleteSharedTag } = useApp();
  const [isCreating, setIsCreating] = useState(false);
  const [newTagName, setNewTagName] = useState('');
  const [newTagColor, setNewTagColor] = useState(COLOR_PALETTE[0]);
  const [newTagCategory, setNewTagCategory] = useState(filterCategory || 'General');
  const [searchQuery, setSearchQuery] = useState('');

  const allTags: SharedTag[] = state.sharedTags || [];

  const filteredTags = allTags.filter(t => {
    const matchesCategory = !filterCategory || t.category === filterCategory;
    const matchesSearch = !searchQuery.trim() || t.name.toLowerCase().includes(searchQuery.toLowerCase().trim());
    return matchesCategory && matchesSearch;
  });

  const toggleTag = (tagId: string) => {
    if (selectedTagIds.includes(tagId)) {
      onChange(selectedTagIds.filter(id => id !== tagId));
    } else {
      if (maxSelection && selectedTagIds.length >= maxSelection) {
        onChange([...selectedTagIds.slice(1), tagId]);
      } else {
        onChange([...selectedTagIds, tagId]);
      }
    }
  };

  const handleCreate = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTagName.trim()) return;

    const created = addUniversalTag({
      name: newTagName.trim(),
      color: newTagColor,
      category: newTagCategory.trim() || 'General',
      usageCount: 1,
      createdAt: Date.now()
    });

    if (created && created.id) {
      toggleTag(created.id);
    }

    setNewTagName('');
    setIsCreating(false);
  };

  return (
    <div className={`space-y-2.5 ${className}`}>
      {/* Header and Filter */}
      <div className="flex items-center justify-between gap-2">
        <div className="flex items-center gap-1.5 text-xs font-semibold text-[#87A96B] uppercase tracking-wider">
          <Tag className="w-3.5 h-3.5" />
          <span>Tags & Labels</span>
          {selectedTagIds.length > 0 && (
            <span className="ml-1 px-1.5 py-0.2 rounded-full bg-[#87A96B]/20 text-[#87A96B] text-[10px]">
              {selectedTagIds.length}
            </span>
          )}
        </div>

        {allowCreate && !isCreating && (
          <button
            type="button"
            onClick={() => setIsCreating(true)}
            className="flex items-center gap-1 text-[11px] font-medium text-[#87A96B] hover:text-[#A3C287] transition-colors py-0.5 px-2 rounded-lg bg-[#87A96B]/10 hover:bg-[#87A96B]/20"
          >
            <Plus className="w-3 h-3" />
            <span>New Tag</span>
          </button>
        )}
      </div>

      {/* Creation Sub-form */}
      {isCreating && (
        <form onSubmit={handleCreate} className="p-3 rounded-xl bg-[#1A2016] border border-[#33402E] space-y-2.5 text-xs animate-in fade-in slide-in-from-top-1 duration-200">
          <div className="flex items-center justify-between">
            <span className="font-semibold text-white flex items-center gap-1">
              <Palette className="w-3.5 h-3.5 text-[#87A96B]" />
              Create Custom Tag
            </span>
            <button
              type="button"
              onClick={() => setIsCreating(false)}
              className="text-gray-400 hover:text-white"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          </div>

          <div className="grid grid-cols-2 gap-2">
            <div>
              <label className="block text-[10px] text-gray-400 mb-1">Tag Name</label>
              <input
                type="text"
                value={newTagName}
                onChange={e => setNewTagName(e.target.value)}
                placeholder="e.g. Deep Work, Leg Day"
                className="w-full px-2.5 py-1.5 rounded-lg bg-[#252D22] border border-[#33402E] text-white text-xs placeholder:text-gray-500 focus:outline-none focus:border-[#87A96B]"
                autoFocus
              />
            </div>
            <div>
              <label className="block text-[10px] text-gray-400 mb-1">Category</label>
              <input
                type="text"
                value={newTagCategory}
                onChange={e => setNewTagCategory(e.target.value)}
                placeholder="e.g. Focus, Fitness"
                className="w-full px-2.5 py-1.5 rounded-lg bg-[#252D22] border border-[#33402E] text-white text-xs placeholder:text-gray-500 focus:outline-none focus:border-[#87A96B]"
              />
            </div>
          </div>

          {/* Color Swatches */}
          <div>
            <label className="block text-[10px] text-gray-400 mb-1.5">Accent Color</label>
            <div className="flex items-center gap-1.5 flex-wrap">
              {COLOR_PALETTE.map(c => (
                <button
                  key={c}
                  type="button"
                  onClick={() => setNewTagColor(c)}
                  className={`w-5 h-5 rounded-full transition-transform ${newTagColor === c ? 'scale-125 ring-2 ring-white' : 'opacity-80 hover:opacity-100'}`}
                  style={{ backgroundColor: c }}
                />
              ))}
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-1">
            <button
              type="button"
              onClick={() => setIsCreating(false)}
              className="px-2.5 py-1 rounded-lg bg-[#252D22] text-gray-300 hover:bg-[#2e372b]"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={!newTagName.trim()}
              className="px-3 py-1 rounded-lg bg-[#87A96B] text-black font-semibold hover:bg-[#76975A] disabled:opacity-50"
            >
              Save Tag
            </button>
          </div>
        </form>
      )}

      {/* Tag Pills List */}
      <div className="flex flex-wrap gap-1.5 max-h-36 overflow-y-auto pr-1">
        {filteredTags.map(tag => {
          const isSelected = selectedTagIds.includes(tag.id);
          return (
            <button
              key={tag.id}
              type="button"
              onClick={() => toggleTag(tag.id)}
              className={`group inline-flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs font-medium transition-all ${
                isSelected
                  ? 'bg-opacity-25 border-2 shadow-sm'
                  : 'bg-[#1E241B] border border-[#33402E] text-gray-300 hover:border-gray-500'
              }`}
              style={{
                borderColor: isSelected ? tag.color : undefined,
                backgroundColor: isSelected ? `${tag.color}25` : undefined,
                color: isSelected ? tag.color : undefined
              }}
            >
              <span
                className="w-2 h-2 rounded-full shrink-0"
                style={{ backgroundColor: tag.color }}
              />
              <span>{tag.name}</span>
              {isSelected && <Check className="w-3 h-3 shrink-0 ml-0.5" />}

              {/* Delete trigger for custom created tags with no usage */}
              {tag.id.startsWith('tag_') && tag.usageCount === 0 && (
                <span
                  role="button"
                  tabIndex={0}
                  onClick={(e) => {
                    e.stopPropagation();
                    deleteSharedTag(tag.id);
                  }}
                  className="opacity-0 group-hover:opacity-100 hover:text-red-400 transition-opacity ml-1 p-0.5"
                  title="Delete unused tag"
                >
                  <Trash2 className="w-2.5 h-2.5" />
                </span>
              )}
            </button>
          );
        })}

        {filteredTags.length === 0 && !isCreating && (
          <p className="text-[11px] text-gray-500 italic py-1">
            No tags found. Click "+ New Tag" to create one.
          </p>
        )}
      </div>
    </div>
  );
};
