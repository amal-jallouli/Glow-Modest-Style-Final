import {
  createElement,
  forwardRef,
  type ComponentPropsWithoutRef,
  type ComponentPropsWithRef,
  type ElementType,
  type InputHTMLAttributes,
  type ButtonHTMLAttributes,
  type SelectHTMLAttributes,
  type TextareaHTMLAttributes,
  type VideoHTMLAttributes,
  type Ref,
} from "react";

// Local primitives for the existing Glow design system: native semantics, existing classes.
type BoxProps<T extends ElementType> = { as?: T } & ComponentPropsWithRef<T>;
export function Box<T extends ElementType = "div">({ as, ...props }: BoxProps<T>) {
  return createElement(as || "div", props);
}
export function Text<T extends ElementType = "p">({ as, ...props }: BoxProps<T>) {
  return createElement(as || "p", props);
}
export function Button({
  variant = "soft",
  className = "",
  type = "button",
  ...props
}: ButtonHTMLAttributes<HTMLButtonElement> & {
  ref?: Ref<HTMLButtonElement>;
  variant?: "primary" | "soft" | "outline" | "plain";
}) {
  return createElement("button", {
    ...props,
    type,
    className: `${variant === "plain" ? "" : `button ${variant}`} ${className}`,
  });
}
export function Panel({ className = "", ...props }: ComponentPropsWithoutRef<"section">) {
  return createElement("section", { ...props, className: `panel ${className}` });
}
export const Input = forwardRef<HTMLInputElement, InputHTMLAttributes<HTMLInputElement>>(
  function Input(props, ref) {
    return createElement("input", { ...props, ref });
  },
);
export const Textarea = forwardRef<
  HTMLTextAreaElement,
  TextareaHTMLAttributes<HTMLTextAreaElement>
>(function Textarea(props, ref) {
  return createElement("textarea", { ...props, ref });
});
export function Select({
  options,
  ...props
}: SelectHTMLAttributes<HTMLSelectElement> & { options: { value: string; label: string }[] }) {
  return createElement(
    "select",
    props,
    options.map((option) =>
      createElement("option", { key: option.value, value: option.value }, option.label),
    ),
  );
}
export const Video = forwardRef<HTMLVideoElement, VideoHTMLAttributes<HTMLVideoElement>>(
  function Video(props, ref) {
    return createElement("video", { ...props, ref });
  },
);
export function Image(props: ComponentPropsWithoutRef<"img">) {
  return createElement("img", props);
}
export function Link(props: ComponentPropsWithoutRef<"a">) {
  return createElement("a", props);
}
export function Progress(props: ComponentPropsWithoutRef<"progress">) {
  return createElement("progress", props);
}
