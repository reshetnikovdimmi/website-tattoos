# PROMPT — add/refactor controller

Read `SPEC_CONTROLLER_CONVENTIONS.md`.

## Checklist

1. Decide endpoint type:
   - page → full view;
   - AJAX fragment → fragment view;
   - mutation → fragment;
   - REST → `@ResponseBody`.
2. Never mix page and fragment in one method.
3. Page method: no `fragment` param, no `::` in return.
4. Fragment method: separate mapping (`params="fragment=grid"` or `/fragment`);
   return only `template::fragment`.
5. Handler methods `public`; no `private @GetMapping`.
6. Controller is thin: params → service → model → view.
7. Update JS:
   - requests send `fragment=grid`/`X-Requested-With`;
   - target receives only fragment;
   - errors use `ErrorModal`.
8. Admin sidebar tabs: anchors use `data-toggle="pill"`; use the delegated
   `.nav-pills [data-toggle="pill"]` handler in `main.js`; never `#tabOption button`.
9. Admin AJAX container: update only `#adminTabContent`; never `$('.tab-content')`
   (nested fragments duplicate ids and break sidebar tabs).
10. Tests:
   - page request → full view;
   - fragment request → fragment view;
   - private-mapping grep is empty.

## Output

Show:
- endpoint table (page/fragment);
- diff;
- compile/test/grep results.
