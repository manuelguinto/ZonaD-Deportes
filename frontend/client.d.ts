declare module 'react-dom/client' {
 export function createRoot(node: Element): {render(node: import('react').ReactNode):void}
}
