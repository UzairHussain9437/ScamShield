// Small helper: builds elements safely (text is never parsed as HTML).
export function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [name, value] of Object.entries(attrs)) node.setAttribute(name, value);
  node.append(...children);
  return node;
}
export const icon = (name) => el("span", { class: "icon", "aria-hidden": "true" }, name);
