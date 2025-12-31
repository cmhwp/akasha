// 树形结构处理工具

export interface TreeNode {
  id: number | string
  parentId?: number | string | null
  children?: TreeNode[]
  [key: string]: any
}

/**
 * 列表转树形结构
 */
export function listToTree<T extends TreeNode>(
  list: T[],
  options: {
    idKey?: string
    parentIdKey?: string
    childrenKey?: string
    rootValue?: any
  } = {}
): T[] {
  const { idKey = 'id', parentIdKey = 'parentId', childrenKey = 'children', rootValue = 0 } = options

  const map = new Map<any, T>()
  const roots: T[] = []

  // 创建映射
  list.forEach(item => {
    map.set((item as any)[idKey], { ...item })
  })

  // 构建树
  list.forEach(item => {
    const node = map.get((item as any)[idKey])!
    const parentId = (item as any)[parentIdKey]

    if (parentId === rootValue || parentId === null || parentId === undefined) {
      roots.push(node)
    } else {
      const parent = map.get(parentId)
      if (parent) {
        if (!parent[childrenKey as keyof T]) {
          ;(parent as any)[childrenKey] = []
        }
        ;(parent as any)[childrenKey].push(node)
      } else {
        // 如果找不到父节点，作为根节点
        roots.push(node)
      }
    }
  })

  return roots
}

/**
 * 树形结构转列表
 */
export function treeToList<T extends TreeNode>(
  tree: T[],
  options: {
    childrenKey?: string
    removeChildren?: boolean
  } = {}
): T[] {
  const { childrenKey = 'children', removeChildren = true } = options
  const result: T[] = []

  function traverse(nodes: T[]) {
    nodes.forEach(node => {
      const children = node[childrenKey as keyof T] as T[] | undefined

      if (removeChildren) {
        const { [childrenKey]: _, ...rest } = node as any
        result.push(rest as T)
      } else {
        result.push(node)
      }

      if (children && children.length > 0) {
        traverse(children)
      }
    })
  }

  traverse(tree)
  return result
}

/**
 * 在树中查找节点
 */
export function findNodeInTree<T extends TreeNode>(
  tree: T[],
  predicate: (node: T) => boolean,
  options: { childrenKey?: string } = {}
): T | null {
  const { childrenKey = 'children' } = options

  for (const node of tree) {
    if (predicate(node)) {
      return node
    }

    const children = node[childrenKey as keyof T] as T[] | undefined
    if (children && children.length > 0) {
      const found = findNodeInTree(children, predicate, options)
      if (found) return found
    }
  }

  return null
}

/**
 * 遍历树
 */
export function traverseTree<T extends TreeNode>(
  tree: T[],
  callback: (node: T, parent: T | null, level: number) => void | boolean,
  options: { childrenKey?: string } = {}
) {
  const { childrenKey = 'children' } = options

  function walk(nodes: T[], parent: T | null = null, level: number = 0) {
    for (const node of nodes) {
      const shouldStop = callback(node, parent, level)
      if (shouldStop === false) return

      const children = node[childrenKey as keyof T] as T[] | undefined
      if (children && children.length > 0) {
        walk(children, node, level + 1)
      }
    }
  }

  walk(tree)
}

/**
 * 过滤树节点
 */
export function filterTree<T extends TreeNode>(
  tree: T[],
  predicate: (node: T) => boolean,
  options: { childrenKey?: string } = {}
): T[] {
  const { childrenKey = 'children' } = options

  return tree
    .map(node => {
      const children = node[childrenKey as keyof T] as T[] | undefined
      const filteredChildren = children ? filterTree(children, predicate, options) : undefined

      return {
        ...node,
        [childrenKey]: filteredChildren
      } as T
    })
    .filter(node => {
      const children = node[childrenKey as keyof T] as T[] | undefined
      return predicate(node) || (children && children.length > 0)
    })
}
