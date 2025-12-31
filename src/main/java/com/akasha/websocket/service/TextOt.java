package com.akasha.websocket.service;

import com.akasha.common.exception.BusinessException;
import com.akasha.common.result.ResultCode;
import com.akasha.websocket.dto.CollabMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Minimal text OT implementation (retain/insert/delete).
 * Component format:
 * - retain: type="retain", count>0
 * - delete: type="delete", count>0
 * - insert: type="insert", text!=null
 */
public final class TextOt {

    private TextOt() {}

    public static List<CollabMessage.TextOpComponent> normalize(List<CollabMessage.TextOpComponent> ops) {
        if (ops == null) return List.of();
        List<CollabMessage.TextOpComponent> out = new ArrayList<>();
        for (CollabMessage.TextOpComponent c : ops) {
            if (c == null || c.getType() == null) continue;
            String t = c.getType();
            if ("retain".equals(t) || "delete".equals(t)) {
                int n = c.getCount() == null ? 0 : c.getCount();
                if (n <= 0) continue;
                append(out, t, n, null);
            } else if ("insert".equals(t)) {
                String s = c.getText();
                if (s == null || s.isEmpty()) continue;
                append(out, t, null, s);
            }
        }
        return out;
    }

    private static void append(List<CollabMessage.TextOpComponent> out, String type, Integer count, String text) {
        if (out.isEmpty()) {
            out.add(CollabMessage.TextOpComponent.builder().type(type).count(count).text(text).build());
            return;
        }
        CollabMessage.TextOpComponent last = out.get(out.size() - 1);
        if (type.equals(last.getType())) {
            if ("insert".equals(type)) {
                last.setText((last.getText() != null ? last.getText() : "") + (text != null ? text : ""));
            } else {
                int a = last.getCount() != null ? last.getCount() : 0;
                int b = count != null ? count : 0;
                last.setCount(a + b);
            }
            return;
        }
        out.add(CollabMessage.TextOpComponent.builder().type(type).count(count).text(text).build());
    }

    public static String apply(String base, List<CollabMessage.TextOpComponent> ops) {
        String src = base != null ? base : "";
        List<CollabMessage.TextOpComponent> normalized = normalize(ops);
        StringBuilder out = new StringBuilder(src.length());
        int idx = 0;
        for (CollabMessage.TextOpComponent c : normalized) {
            String t = c.getType();
            if ("retain".equals(t)) {
                int n = c.getCount();
                if (idx + n > src.length()) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "OT retain越界");
                }
                out.append(src, idx, idx + n);
                idx += n;
            } else if ("delete".equals(t)) {
                int n = c.getCount();
                if (idx + n > src.length()) {
                    throw new BusinessException(ResultCode.PARAM_ERROR, "OT delete越界");
                }
                idx += n;
            } else if ("insert".equals(t)) {
                out.append(c.getText() != null ? c.getText() : "");
            }
        }
        out.append(src.substring(idx));
        return out.toString();
    }

    /**
     * Transform opA against opB (both based on same revision), producing opA'.
     * Tie-break rule: when both insert at same position, smaller clientId wins.
     */
    public static List<CollabMessage.TextOpComponent> transform(List<CollabMessage.TextOpComponent> opA,
                                                                List<CollabMessage.TextOpComponent> opB,
                                                                String clientIdA,
                                                                String clientIdB) {
        List<CollabMessage.TextOpComponent> a = normalize(opA);
        List<CollabMessage.TextOpComponent> b = normalize(opB);

        int ia = 0, ib = 0;
        int offA = 0, offB = 0;

        List<CollabMessage.TextOpComponent> out = new ArrayList<>();

        while (ia < a.size() || ib < b.size()) {
            CollabMessage.TextOpComponent ca = ia < a.size() ? a.get(ia) : null;
            CollabMessage.TextOpComponent cb = ib < b.size() ? b.get(ib) : null;

            // A insert
            if (ca != null && "insert".equals(ca.getType())) {
                // If both insert, order by clientId to get deterministic convergence.
                if (cb != null && "insert".equals(cb.getType())) {
                    int cmp = safeStr(clientIdA).compareTo(safeStr(clientIdB));
                    if (cmp <= 0) {
                        append(out, "insert", null, ca.getText());
                        ia++;
                        continue;
                    }
                    // B insert goes first => A retains its length
                    append(out, "retain", cb.getText().length(), null);
                    ib++;
                    continue;
                }
                append(out, "insert", null, ca.getText());
                ia++;
                continue;
            }

            // B insert shifts A forward => A retains inserted length
            if (cb != null && "insert".equals(cb.getType())) {
                append(out, "retain", cb.getText().length(), null);
                ib++;
                continue;
            }

            if (ca == null && cb == null) break;

            int lenA = ca == null ? 0 : componentLength(ca);
            int lenB = cb == null ? 0 : componentLength(cb);
            int min = minPositive(lenA - offA, lenB - offB);

            if (min <= 0) {
                // advance exhausted component(s)
                if (ca != null && offA >= componentLength(ca)) { ia++; offA = 0; }
                if (cb != null && offB >= componentLength(cb)) { ib++; offB = 0; }
                continue;
            }

            String ta = ca != null ? ca.getType() : "retain";
            String tb = cb != null ? cb.getType() : "retain";

            if ("retain".equals(ta) && "retain".equals(tb)) {
                append(out, "retain", min, null);
            } else if ("delete".equals(ta) && "retain".equals(tb)) {
                append(out, "delete", min, null);
            } else if ("retain".equals(ta) && "delete".equals(tb)) {
                // B deletes => A skips those chars (do nothing)
            } else if ("delete".equals(ta) && "delete".equals(tb)) {
                // both delete same region => A skips
            } else {
                throw new BusinessException(ResultCode.PARAM_ERROR, "Unsupported OT transform combination");
            }

            offA += min;
            offB += min;

            if (ca != null && offA >= componentLength(ca)) { ia++; offA = 0; }
            if (cb != null && offB >= componentLength(cb)) { ib++; offB = 0; }
        }

        return normalize(out);
    }

    private static int componentLength(CollabMessage.TextOpComponent c) {
        if ("insert".equals(c.getType())) {
            return c.getText() != null ? c.getText().length() : 0;
        }
        return c.getCount() != null ? c.getCount() : 0;
    }

    private static int minPositive(int a, int b) {
        int aa = a <= 0 ? Integer.MAX_VALUE : a;
        int bb = b <= 0 ? Integer.MAX_VALUE : b;
        int m = Math.min(aa, bb);
        return m == Integer.MAX_VALUE ? 0 : m;
    }

    private static String safeStr(String s) {
        return s != null ? s : "";
    }
}

