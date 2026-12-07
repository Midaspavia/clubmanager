import { type ClassValue, clsx } from "clsx";
import { twMerge } from "tailwind-merge";

/**
 * Merge Tailwind CSS class names, removing duplicates and resolving conflicts.
 * @param inputs - An array of class names or class name objects to merge.
 * @returns A single string of merged class names.
 */
export function styleMerge(...inputs: ClassValue[]) {
    return twMerge(clsx(inputs));
}
