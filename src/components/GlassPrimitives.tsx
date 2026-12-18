import React from "react";
import { Search, X } from "lucide-react";

interface CapsuleSearchBarProps {
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
  onSubmit?: () => void;
}

export const CapsuleSearchBar: React.FC<CapsuleSearchBarProps> = ({
  value,
  onChange,
  placeholder,
  onSubmit,
}) => {
  return (
    <form
      onSubmit={(e) => {
        e.preventDefault();
        onSubmit?.();
      }}
      className="flex h-[52px] w-full items-center gap-2.5 rounded-full border border-white/80 bg-[#E8F0ED] px-4 text-[#0E2D29] shadow-md"
    >
      <Search className="h-5 w-5 shrink-0 text-[#3C5E58]" aria-hidden="true" />
      <input
        type="text"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        placeholder={placeholder}
        className="w-full bg-transparent text-sm font-medium text-[#0E2D29] placeholder:text-[#3C5E58]/70 focus:outline-none"
      />
      {value && (
        <button
          type="button"
          onClick={() => onChange("")}
          aria-label="Hapus pencarian"
          className="flex h-8 w-8 shrink-0 items-center justify-center rounded-full text-[#3C5E58] transition-colors hover:bg-[#0D2E2A]/10"
        >
          <X className="h-4 w-4" />
        </button>
      )}
    </form>
  );
};

interface CircularProgressRingProps {
  progress: number; // 0..1
  label: string;
  subLabel: string;
  size?: number;
}

export const CircularProgressRing: React.FC<CircularProgressRingProps> = ({
  progress,
  label,
  subLabel,
  size = 88,
}) => {
  const clamped = Math.max(0, Math.min(1, progress));
  const stroke = 8;
  const radius = (size - stroke) / 2;
  const circumference = 2 * Math.PI * radius;
  const dashOffset = circumference * (1 - clamped);

  return (
    <div
      className="relative flex shrink-0 items-center justify-center"
      style={{ width: size, height: size }}
    >
      <svg width={size} height={size} className="-rotate-90">
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke="rgba(14, 45, 41, 0.14)"
          strokeWidth={stroke}
        />
        <circle
          cx={size / 2}
          cy={size / 2}
          r={radius}
          fill="none"
          stroke="#26433E"
          strokeWidth={stroke}
          strokeLinecap="round"
          strokeDasharray={circumference}
          strokeDashoffset={dashOffset}
          className="transition-[stroke-dashoffset] duration-300"
        />
      </svg>
      <div className="absolute inset-0 flex flex-col items-center justify-center text-center">
        <span className="text-base font-bold leading-none text-[#0E2D29] tabular-nums">
          {label}
        </span>
        <span className="mt-0.5 text-[10px] font-medium text-[#3C5E58]">
          {subLabel}
        </span>
      </div>
    </div>
  );
};

export const WordCountBarChart: React.FC<{
  bars: Array<{ label: string; value: number }>;
}> = ({ bars }) => {
  const safeBars =
    bars.length > 0
      ? bars.slice(0, 6)
      : [
          { label: "Bab 1", value: 0 },
          { label: "Bab 2", value: 0 },
          { label: "Bab 3", value: 0 },
        ];
  const maxVal = Math.max(1, ...safeBars.map((b) => b.value));

  return (
    <div className="w-full">
      <div className="flex h-[82px] items-end justify-around gap-2">
        {safeBars.map((b, idx) => {
          const ratio = Math.max(0.08, Math.min(1, b.value / maxVal));
          const pct = Math.round(ratio * 100);
          return (
            <div
              key={`${b.label}-${idx}`}
              className="flex h-full flex-1 flex-col items-center justify-end"
              title={`${b.label}: ${b.value} kata`}
            >
              <div className="relative flex h-full w-6 items-end overflow-hidden rounded-lg bg-[#6EE7B7]/20">
                <div
                  className="w-full rounded-lg transition-all duration-300"
                  style={{
                    height: `${pct}%`,
                    backgroundColor:
                      b.value > 0 ? "#6EE7B7" : "rgba(110, 231, 183, 0.35)",
                  }}
                />
              </div>
            </div>
          );
        })}
      </div>
      <div className="mt-2 flex items-center justify-around gap-1">
        {safeBars.map((b, idx) => (
          <span
            key={`${b.label}-lbl-${idx}`}
            className="max-w-[56px] truncate text-center text-[11px] font-medium text-[#B7D1CB]"
          >
            {b.label}
          </span>
        ))}
      </div>
    </div>
  );
};

export const ActivityWaveChart: React.FC<{ points: number[] }> = ({
  points,
}) => {
  const safePoints =
    points.length >= 2 ? points : [12, 34, 29, 52, 48, 69, 85];
  const w = 260;
  const h = 74;
  const maxP = Math.max(1, ...safePoints);
  const stepX = w / Math.max(1, safePoints.length - 1);

  const coords = safePoints.map((v, i) => {
    const ratio = Math.max(0.08, Math.min(0.95, v / maxP));
    return {
      x: i * stepX,
      y: h - ratio * (h * 0.82) - 4,
    };
  });

  let strokePath = `M ${coords[0].x} ${coords[0].y}`;
  for (let i = 0; i < coords.length - 1; i++) {
    const p0 = coords[i];
    const p1 = coords[i + 1];
    const midX = (p0.x + p1.x) / 2;
    strokePath += ` C ${midX} ${p0.y}, ${midX} ${p1.y}, ${p1.x} ${p1.y}`;
  }
  const fillPath = `${strokePath} L ${coords[coords.length - 1].x} ${h} L ${coords[0].x} ${h} Z`;

  return (
    <svg
      viewBox={`0 0 ${w} ${h}`}
      className="h-[74px] w-full overflow-visible"
      aria-hidden="true"
    >
      <defs>
        <linearGradient id="waveFillGrad" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#6EE7B7" stopOpacity="0.35" />
          <stop offset="100%" stopColor="#6EE7B7" stopOpacity="0" />
        </linearGradient>
      </defs>
      <path d={fillPath} fill="url(#waveFillGrad)" />
      <path
        d={strokePath}
        fill="none"
        stroke="#6EE7B7"
        strokeWidth="3"
        strokeLinecap="round"
      />
      {coords.map((pt, i) => (
        <g key={i}>
          <circle cx={pt.x} cy={pt.y} r="3.5" fill="#F8FBFA" />
          <circle cx={pt.x} cy={pt.y} r="2" fill="#6EE7B7" />
        </g>
      ))}
    </svg>
  );
};
