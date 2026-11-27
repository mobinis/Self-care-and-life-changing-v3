import React from 'react';

interface CairnMarkProps {
  size?: number;
  className?: string;
  emberTop?: boolean;
  tight?: boolean;
}

export const CairnMark: React.FC<CairnMarkProps> = ({
  size = 24,
  className = '',
  emberTop = true,
  tight = true,
}) => {
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox={tight ? '24 26 60 56' : '0 0 108 108'}
      width={size}
      height={size}
      className={className}
      aria-hidden="true"
    >
      <path
        fill="currentColor"
        d="M37,62 H71 A7,7 0 0 1 78,69 A7,7 0 0 1 71,76 H37 A7,7 0 0 1 30,69 A7,7 0 0 1 37,62 Z"
      />
      <path
        fill="currentColor"
        d="M41,46 H64 A6.5,6.5 0 0 1 70.5,52.5 A6.5,6.5 0 0 1 64,59 H41 A6.5,6.5 0 0 1 34.5,52.5 A6.5,6.5 0 0 1 41,46 Z"
      />
      <path
        fill={emberTop ? 'var(--ember)' : 'currentColor'}
        d="M50,32 H61 A5.5,5.5 0 0 1 66.5,37.5 A5.5,5.5 0 0 1 61,43 H50 A5.5,5.5 0 0 1 44.5,37.5 A5.5,5.5 0 0 1 50,32 Z"
      />
    </svg>
  );
};
