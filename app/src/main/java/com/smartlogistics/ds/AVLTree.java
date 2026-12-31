package com.smartlogistics.ds;

import com.smartlogistics.model.Shipment;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom Self-Balancing AVL Tree maintaining sorted Shipment records keyed by Shipment ID.
 * Implements LL, RR, LR, and RL rotations and logs every rotation for MCA ADS visualization.
 * Time Complexity: O(log n) insert, delete, search.
 */
public class AVLTree {

    public static class Node {
        public String key;
        public Shipment value;
        public int height;
        public Node left;
        public Node right;

        public Node(String key, Shipment value) {
            this.key = key;
            this.value = value;
            this.height = 1;
        }
    }

    private Node root;
    private int size;
    private final List<String> rotationLog = new ArrayList<>();

    public void clear() {
        root = null;
        size = 0;
        rotationLog.clear();
    }

    public int size() {
        return size;
    }

    public int getHeight() {
        return height(root);
    }

    public Node getRoot() {
        return root;
    }

    public List<String> getRotationLog() {
        return new ArrayList<>(rotationLog);
    }

    private int height(Node n) {
        return n == null ? 0 : n.height;
    }

    public int getBalanceFactor(Node n) {
        return n == null ? 0 : height(n.left) - height(n.right);
    }

    private void updateHeight(Node n) {
        n.height = 1 + Math.max(height(n.left), height(n.right));
    }

    private Node rotateRight(Node y, String reason) {
        Node x = y.left;
        Node t2 = x.right;

        x.right = y;
        y.left = t2;

        updateHeight(y);
        updateHeight(x);

        logRotation(reason + " right-rotate @ " + y.key + " -> new root " + x.key);
        return x;
    }

    private Node rotateLeft(Node x, String reason) {
        Node y = x.right;
        Node t2 = y.left;

        y.left = x;
        x.right = t2;

        updateHeight(x);
        updateHeight(y);

        logRotation(reason + " left-rotate @ " + x.key + " -> new root " + y.key);
        return y;
    }

    private void logRotation(String entry) {
        if (rotationLog.size() > 25) {
            rotationLog.remove(0);
        }
        rotationLog.add(entry);
    }

    public void insert(Shipment shipment) {
        if (shipment == null) return;
        String key = shipment.getId().trim().toUpperCase();
        root = insertNode(root, key, shipment);
    }

    private Node insertNode(Node node, String key, Shipment shipment) {
        if (node == null) {
            size++;
            return new Node(key, shipment);
        }

        int cmp = key.compareTo(node.key);
        if (cmp < 0) {
            node.left = insertNode(node.left, key, shipment);
        } else if (cmp > 0) {
            node.right = insertNode(node.right, key, shipment);
        } else {
            node.value = shipment;
            return node;
        }

        updateHeight(node);
        return rebalance(node);
    }

    public void delete(String id) {
        if (id == null) return;
        root = deleteNode(root, id.trim().toUpperCase());
    }

    private Node deleteNode(Node node, String key) {
        if (node == null) return null;

        int cmp = key.compareTo(node.key);
        if (cmp < 0) {
            node.left = deleteNode(node.left, key);
        } else if (cmp > 0) {
            node.right = deleteNode(node.right, key);
        } else {
            size--;
            if (node.left == null || node.right == null) {
                node = (node.left != null) ? node.left : node.right;
            } else {
                Node successor = minNode(node.right);
                node.key = successor.key;
                node.value = successor.value;
                node.right = deleteNode(node.right, successor.key);
                size++; // compensate inner decrement
            }
        }

        if (node == null) return null;
        updateHeight(node);
        return rebalance(node);
    }

    private Node rebalance(Node node) {
        int balance = getBalanceFactor(node);

        // Left-Left
        if (balance > 1 && getBalanceFactor(node.left) >= 0) {
            return rotateRight(node, "[LL]");
        }
        // Left-Right
        if (balance > 1 && getBalanceFactor(node.left) < 0) {
            node.left = rotateLeft(node.left, "[LR step1]");
            return rotateRight(node, "[LR step2]");
        }
        // Right-Right
        if (balance < -1 && getBalanceFactor(node.right) <= 0) {
            return rotateLeft(node, "[RR]");
        }
        // Right-Left
        if (balance < -1 && getBalanceFactor(node.right) > 0) {
            node.right = rotateRight(node.right, "[RL step1]");
            return rotateLeft(node, "[RL step2]");
        }
        return node;
    }

    private Node minNode(Node n) {
        Node curr = n;
        while (curr.left != null) curr = curr.left;
        return curr;
    }

    public Shipment search(String id) {
        if (id == null) return null;
        String key = id.trim().toUpperCase();
        Node curr = root;
        while (curr != null) {
            int cmp = key.compareTo(curr.key);
            if (cmp == 0) return curr.value;
            curr = (cmp < 0) ? curr.left : curr.right;
        }
        return null;
    }

    public List<Shipment> inOrderTraversal() {
        List<Shipment> result = new ArrayList<>();
        inOrder(root, result);
        return result;
    }

    private void inOrder(Node node, List<Shipment> out) {
        if (node == null) return;
        inOrder(node.left, out);
        out.add(node.value);
        inOrder(node.right, out);
    }

    public List<String> preOrderKeys() {
        List<String> keys = new ArrayList<>();
        preOrder(root, keys);
        return keys;
    }

    private void preOrder(Node node, List<String> out) {
        if (node == null) return;
        out.add(node.key);
        preOrder(node.left, out);
        preOrder(node.right, out);
    }
}
