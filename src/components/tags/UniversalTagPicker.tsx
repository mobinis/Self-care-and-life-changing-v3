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
  '#3D7A5A', // Sage Green (--cat-green)
  '#4E6E8E', // Slate Blue (--cat-blue)
  '#B86A36', // Warm Amber (--cat-amber)
  '#6E5A8A', // Muted Plum (--cat-purple)
  '#A65252', // Soft Crimson (--cat-red)
  '#FF7A45', // Ember (--ember)
  '#7B7870', // Warm Neutral (--cat-neutral)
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
  const [searchQuery, _setSearchQuery] = useState('');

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
        <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--ok)] uppercase tracking-wider">
          <Tag className="w-3.5 h-3.5" />
          <span>Tags & Labels</span>
          {selectedTagIds.length > 0 && (
            <span className="ml-1 px-1.5 py-0.5 rounded-full bg-[var(--surface-sunken)] text-[var(--ok)] text-[10px] tabular-nums">
              {selectedTagIds.length}
            </span>
          )}
        </div>

        {allowCreate && !isCreating && (
          <button
            type="button"
            onClick={() => setIsCreating(true)}
            className="min-h-[44px] flex items-center gap-1 text-xs font-semibold text-[var(--accent)] hover:opacity-85 transition-opacity px-3 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)]"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>New Tag</span>
          </button>
        )}
      </div>

      {/* Creation Sub-form */}
      {isCreating && (
        <form onSubmit={handleCreate} className="p-3 rounded-xl bg-[var(--surface-raised)] border border-[var(--line)] space-y-2.5 text-xs">
          <div className="flex items-center justify-between">
            <span className="font-semibold text-[var(--text)] flex items-center gap-1.5">
              <Palette className="w-3.5 h-3.5 text-[var(--ok)]" />
              Create Custom Tag
            </span>
            <button
              type="button"
              onClick={() => setIsCreating(false)}
              aria-label="Close new tag form"
              className="min-w-[44px] min-h-[44px] rounded-lg flex items-center justify-center text-[var(--text-muted)] hover:text-[var(--text)]"
            >
              <X className="w-4 h-4" />
            </button>
          </div>

          <div className="grid grid-cols-2 gap-2">
            <div>
              <label className="block text-[10px] text-[var(--text-muted)] mb-1">Tag Name</label>
              <input
                type="text"
                value={newTagName}
                onChange={e => setNewTagName(e.target.value)}
                placeholder="e.g. Deep Work, Leg Day"
                className="w-full min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] text-xs placeholder:text-[var(--text-dim)] focus:outline-none focus:border-[var(--accent)]"
                autoFocus
              />
            </div>
            <div>
              <label className="block text-[10px] text-[var(--text-muted)] mb-1">Category</label>
              <input
                type="text"
                value={newTagCategory}
                onChange={e => setNewTagCategory(e.target.value)}
                placeholder="e.g. Focus, Fitness"
                className="w-full min-h-[44px] px-2.5 py-1.5 rounded-lg bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text)] text-xs placeholder:text-[var(--text-dim)] focus:outline-none focus:border-[var(--accent)]"
              />
            </div>
          </div>

          {/* Color Swatches */}
          <div>
            <label className="block text-[10px] text-[var(--text-muted)] mb-1.5">Accent Color</label>
            <div className="flex items-center gap-1.5 flex-wrap">
              {COLOR_PALETTE.map(c => (
                <button
                  key={c}
                  type="button"
                  onClick={() => setNewTagColor(c)}
                  aria-label={`Select color ${c}`}
                  className="min-w-[44px] min-h-[44px] rounded-xl flex items-center justify-center"
                >
                  <span
                    className={`w-6 h-6 rounded-full ${newTagColor === c ? 'ring-2 ring-[var(--text)]' : 'opacity-80 hover:opacity-100'}`}
                    style={{ backgroundColor: c }}
                  />
                </button>
              ))}
            </div>
          </div>

          <div className="flex justify-end gap-2 pt-1">
            <button
              type="button"
              onClick={() => setIsCreating(false)}
              className="min-h-[44px] px-3 py-1.5 rounded-xl bg-[var(--surface-sunken)] border border-[var(--line)] text-[var(--text-muted)] hover:text-[var(--text)] font-semibold"
            >
              Cancel
            </button>
            <button
              type="submit"
              disabled={!newTagName.trim()}
              className="min-h-[44px] px-3.5 py-1.5 rounded-xl bg-[var(--primary)] text-[var(--on-primary)] font-semibold hover:opacity-90 disabled:opacity-50"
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
            <div key={tag.id} className="inline-flex items-center gap-1">
              <button
                type="button"
                onClick={() => toggleTag(tag.id)}
                aria-pressed={isSelected}
                className={`min-h-[44px] inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl text-xs font-medium transition-colors border ${
                  isSelected
                    ? 'border-2 font-semibold'
                    : 'bg-[var(--surface-sunken)] border-[var(--line)] text-[var(--text-muted)] hover:border-[var(--line-strong)]'
                }`}
                style={{
                  borderColor: isSelected ? tag.color : undefined,
                  backgroundColor: isSelected ? `${tag.color}20` : undefined,
                  color: isSelected ? tag.color : undefined
                }}
              >
                <span
                  className="w-2 h-2 rounded-full shrink-0"
                  style={{ backgroundColor: tag.color }}
                />
                <span>{tag.name}</span>
                {isSelected && <Check className="w-3 h-3 shrink-0 ml-0.5" />}
              </button>
              {tag.id.startsWith('tag_') && tag.usageCount === 0 && (
                <button
                  type="button"
                  onClick={() => deleteSharedTag(tag.id)}
                  className="min-w-[44px] min-h-[44px] rounded-xl text-[var(--text-dim)] hover:text-[var(--danger)] flex items-center justify-center"
                  title="Delete unused tag"
                  aria-label={`Delete unused tag ${tag.name}`}
                >
                  <Trash2 className="w-3.5 h-3.5" />
                </button>
              )}
            </div>
          );
        })}

        {filteredTags.length === 0 && !isCreating && (
          <p className="text-[11px] text-[var(--text-muted)] italic py-1">
            No tags found. Click "+ New Tag" to create one.
          </p>
        )}
      </div>
    </div>
  );
};
