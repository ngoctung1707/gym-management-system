import { type ClassValue, clsx } from "clsx";
import { extendTailwindMerge } from "tailwind-merge";

const merge = extendTailwindMerge<"type-style">({
  extend: {
    classGroups: { "type-style": [{ type: [() => true] }] },
  },
});

export function cn(...inputs: ClassValue[]) {
  return merge(clsx(inputs));
}
