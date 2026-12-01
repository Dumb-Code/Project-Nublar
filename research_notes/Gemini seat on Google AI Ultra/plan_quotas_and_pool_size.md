# Google Antigravity quotas by Google AI tier, and pool size in API-priced dollars (as of 2026-12-01)

Labels: [G] = Google's statement; [U] = user measurement or report; [I] = my inference; [3P] = third-party article (not primary).
Caveat on method: WebFetch returns a model-written summary of each page, not raw text. Quotes below are as returned; re-check the key ones in a browser before a purchase decision. Model names (Gemini 4 Neon/Carbon/Hydrogen/Argon, Opus 5.5) are as the fetched pages gave them.

## 1. Tiers, US prices, what each includes for Antigravity

### Takeaway
Google has a $19.99 Pro, a $99.99 "Ultra 5x" and a $199.99 "Ultra 20x" (named 5x/20x relative to Pro). Google publishes only multipliers, never token or dollar numbers. The $200 tier is the "20x" one, so "Google AI Ultra at about $200" = 20x Pro.

### Cited Findings
- [G] Plans page: AI Pro $19.99/mo monthly or $199.99/yr; the savings calculator shows a "$99.99/mo - Ultra plans are billed monthly only" line. The page did not clearly price 5x vs 20x separately, and showed no Plus price. — [one.google.com/about/google-ai-plans](https://one.google.com/about/google-ai-plans/)
- [G] Same page, usage limits row: Plus "Two times (non-AI plans)", Pro "Four times", Ultra 5x "5x (Pro plan)", Ultra 20x "20x (Pro plan)". Antigravity agent requests: Plus "Limited", Ultra 5x "Higher", Ultra 20x "Highest". — same URL
- [G] Plans page "Google Flow credits" per month: Plus 200, Pro 1,000, Ultra 5x 10,000, Ultra 20x 25,000; Colab units 200/1,000/2,000 etc. So the "25,000 credits" on the Ultra row are Flow (video) credits, not Antigravity credits. — same URL
- [G] Antigravity pricing page: Individuals $0 "Baseline agent quota refreshed weekly"; AI Pro "Generous agent quota refreshed every 5 hours and higher weekly limits"; AI Ultra "Highest agent quota refreshed every 5 hours and maximum weekly limits" plus AI credit overages. Prices not on the page. — [antigravity.google/pricing](https://antigravity.google/pricing)
- [G] Google announcement, 19 May 2026: Pro $20; new Ultra $100 "has a rate limit of 5X worth of tokens compared to the $20/month Pro plan"; top Ultra cut from $250 to $200 (20X). Same ratios in promo periods. — [antigravity.google/blog/changes-to-antigravity-plans](https://antigravity.google/blog/changes-to-antigravity-plans)
- [G] Same post: AI credits removed from base Google AI plans; base entitlements raised to compensate; AI credits "used solely as an overage mechanism". A $100 bonus-credit promo for Ultra expired 25 May 2026. — same URL
- [3P] The Register, 12 Mar 2026: Ultra then $249.99; credits purchasable at $25 per 2,500. — [theregister.com](https://www.theregister.com/2026/03/12/users_protest_as_google_antigravity/)
- [G] Plans doc: Workspace accounts get no Antigravity plans. Bring-your-own-key for extra limits is not supported. — [antigravity.google/docs/plans.md](https://antigravity.google/docs/plans.md)

### Inferences
- [I] Your earlier note "Ultra includes 25,000 AI credits that extend Antigravity" is probably wrong: the 25,000 is Flow credits, and Google says Antigravity credits are now overage-only and bought separately. Mark as contradicted.
- [I] "Ultra 5x" costs $99.99 and "20x" $199.99; the "$99.99" line is the only 5x price I saw on Google's own page (page was ambiguous).

### Gaps
- Plus price and exact Plus/Antigravity inclusion not shown on fetched page.

## 2. Published rate-limit rules

### Takeaway
Google publishes: 5-hour refresh plus weekly cap on Pro/Ultra, shared Gemini pool weighted by API price, separate fixed pool for non-Gemini models, credits only for overage. It publishes no absolute numbers and reserves the right to change.

### Cited Findings
- [G] Ultra: "highest, most generous quota, refreshed every five hours" and "highest weekly rate limits"; Pro: "refreshed every five hours until the weekly limit is reached"; limits "primarily determined by available capacity and exist to prevent abuse", "correlate with the amount of work done by the agent", "subject to modification". — [plans.md](https://antigravity.google/docs/plans.md)
- [G] All Gemini models (Flash and Pro class) share ONE limit "drawn down according to API pricing" (example: if Flash is 8x cheaper than Pro, X Pro tokens or 8X Flash tokens or a mix). Non-Gemini models "remain on a separate fixed rate limit". — [May 19 post](https://antigravity.google/blog/changes-to-antigravity-plans)
- [G] Credits: setting "AI Credit Overages" = Never (wait for refresh) or Always (use credits when baseline is exhausted, back to baseline at refresh); billed at "standard Gemini Enterprise consumption pricing". Docs say nothing on fallback model, per-credit value, or rollover. — [plans.md](https://antigravity.google/docs/plans.md), [CLI plans view](https://antigravity.google/docs/plans?app=cli)
- [G] Remaining baseline quota is shown on the Settings page; docs give no other method. — [CLI plans view](https://antigravity.google/docs/plans?app=cli)
- [G] `/usage` text (quoted by a user) says quota is "consumed proportionally to the cost of the tokens". Google staff reply, 11 Nov 2026: cached input tokens weigh much less than uncached input; no headless multiplier. — [forum thread](https://discuss.ai.google.dev/t/headless-agy-p-quota-consumption-vs-interactive-cli-on-google-ai-ultra-krw-300-000-mo/198073)
- [U] Weekly quota "equivalent to 3x 5-hour refresh usage" (user observation of the UI, 27 Jun 2026). — [thread](https://discuss.ai.google.dev/t/ultra-plan-mathematics-usage/172840)
- [U] Google once advertised Ultra "no weekly rate limits", later "higher weekly rate limits" (Feb to Mar 2026). — [thread](https://discuss.ai.google.dev/t/feedback-critical-concerns-regarding-ultra-quota-reductions-loss-of-transparency-and-broken-promises/136174)
- [G] Dec 2025 announcement: paid tiers "priority access", five-hour reset. — [blog.google](https://blog.google/feed/new-antigravity-rate-limits-pro-ultra-subsribers/)

### Inferences
- [I] Weekly cap is about 3 five-hour windows, so a heavy user can empty the week in about 15 hours of full-rate use, then waits days.

### Gaps
- Fallback behavior at the limit, credit-to-dollar rate, rollover: not documented on pages I opened. The CLI docs page redirects; I did not read its text.

## 3. What subscribers measured

### Takeaway
The only dollar-calibrated measurement is a GitHub issue on agy 1.5.16/1.5.17: about $6.00 of API-priced use (uncached rates $3/M in, $15/M out) per 1 weekly percentage point on Gemini 4 Neon, so about $600/week at 100%. Tier is not stated. One heavy run suggests about $1,700 per week. No Ultra-tier weekly dollar total from a log tool was found.

### Cited Findings
- [U] Issue #1890 (opened 26 Nov 2026, "consumer OAuth plan"): default agent, 12,000 in + ~3,000 out tokens = ~$0.08, consumed ~0.0135 weekly pp and ~0.054 5-hour pp, i.e. $6.00 per weekly pp, 4 five-hour pp per weekly pp (constant across runs). Custom agent in 1.5.17 burned 4x (about $1.50 per pp), described by a collaborator as intentional on 27 Nov, then "reverted" on 30 Nov (stated reason: abuse). The revert comment is the Google-side word; 606 thumbs-down on the earlier reply. — [github.com/google-antigravity/antigravity-cli/issues/1890](https://github.com/google-antigravity/antigravity-cli/issues/1890)
- [U] Same issue, wbkepler, 33-minute headless `agy -p` + SKILL run: +$17.67 spend, 5-hour quota 93.0 to 89.9 (3.1 pp), weekly 25.6 to 24.6 (1.0 pp); 38.2M tokens, 96.8% cache hit. Tier not stated. — same URL
- [U] Same issue: users reported a 5-hour limit drained in 10 to 45 minutes versus 4 to 5 hours before (1.5.17); one Ultra user said Gemini "feels so fast". 608.28M tokens, 3,137 requests over 26 to 30 Nov by one user. — same URL
- [U] Ultra (KRW 300,000, so the $200 tier), 4 Nov 2026, `gemini-4-argon-high`: three short prompts used 307 to 418 ppm per token of 5-hour quota (interactive vs headless resumed); cold `agy -p` 2.5 to 7.2x worse; Flash about 0.98x. — [thread](https://discuss.ai.google.dev/t/headless-agy-p-quota-consumption-vs-interactive-cli-on-google-ai-ultra-krw-300-000-mo/198073), [GitHub #1411](https://github.com/google-antigravity/antigravity-cli/issues/1411)
- [U] Forum titles (not opened): 20 Nov 2026 a 7.7-minute `gemini-4-hydrogen-high` run used about 43% of weekly Gemini quota; 25 Nov 2026 weekly Gemini quota drained to 0.00% in about 3 days (tier not known). — listed on the thread above
- [U] 23 Jun 2026 Ultra user: Gemini weekly 77% and Claude/GPT weekly 60% used after two 2-hour sessions; about 4 productive hours before limits bit. — [thread](https://discuss.ai.google.dev/t/tokenomics-for-ultra-vamonos/172347)
- [U] Ultra 20x: "20% weekly limit gone in one hour" (about Jul 2026, quote from a search snippet only). — [thread](https://discuss.ai.google.dev/t/antigravity-starter-gemini-quota-dropped-to-0-instantly-with-no-output-generated/174127/2)
- [U] Sporadic 0% weekly lockouts with zero use on Pro/Ultra (Feb to Jul 2026), no official acknowledgement found. — [thread](https://discuss.ai.google.dev/t/bug-report-weekly-quota-stuck-at-0-for-2-weeks-despite-zero-usage/174015)
- [3P] Ultra user fell from 300M+ input tokens a week to under 9M after a change (Reddit, relayed, undated). — [korben.info](https://korben.info/en/google-antigravity-free-to-275-per-month.html)
- [3P] tokenusage (`tu antigravity`, `tu weekly`) reads local Antigravity logs and estimates cost from the LiteLLM price table; cost can be $0 for unnamed models. No published Ultra weekly total found. — [docs.rs/tokenusage](https://docs.rs/crate/tokenusage/1.4.0/source/README.md)

### Inferences
- [I] Your Pro measurement (about $110 to $120/week default agent) times 5 = $550 to $600, matching $6/pp x 100 = $600. So the $6/pp rate probably comes from a 5x account (or Pro with different pricing); not provable.
- [I] wbkepler: 1.0 pp (rounding range 0.9 to 1.1) for $17.67 gives $1,600 to $1,950 per week; and 3.1% of 5h window gives about $570 per window, ~3x → $1,700. Consistent with a 20x account at about 15x to 17x Pro. Tier not stated, so this is a guess.
- [I] Estimate for 20x: 20 x $110 to $120 = $2,200 to $2,400 at Pro default-agent rates; evidence-based range $1,600 to $2,400 per week. For 5x: $450 to $600. For Pro: $30 (custom agent) to $120. These use API prices at the reporters' assumptions, include cache effects unevenly, and Google can change weights without notice (4x swing in one week).
- [I] Versus your pools: Claude Ultra about $2,500 Opus + $630 Fable per week; ChatGPT Pro 200 about $1,100 per week. Google 20x at about $1,600 to $2,400 is comparable to ChatGPT and below Claude, if the quota is real and not cut again.

### Gaps
- No screenshot-based Ultra weekly total with a stated tier and date; the 20 Nov and 25 Nov threads' bodies were not opened.
- No measurement for Claude models inside Antigravity in dollars.

## 4. Headless and scripted use

### Takeaway
Headless `agy -p`, interactive and `agy acp` share the same 5-hour and weekly buckets and per-token weights. Calling it from another agent is permitted if unmodified and for one person; cold cache makes short headless calls cost more quota.

### Cited Findings
- [G] FAQ: running unmodified CLI headless (`agy -p`), including as a tool or subagent from another harness, is permitted; not permitted: using entitlements or OAuth tokens inside third-party software, repurposing agy as a raw model proxy for an external agent loop, or sharing/pooling accounts. Violations may suspend access. — [antigravity.google/docs/faq](https://antigravity.google/docs/faq)
- [G] Google staff, 6 Nov 2026: "Yes" `agy -p` is supported for single personal account scripting and CI; same buckets and weights as interactive; wrappers and account pooling not allowed. — [GitHub #1411](https://github.com/google-antigravity/antigravity-cli/issues/1411)
- [G] 11 Nov 2026 staff: no headless multiplier; cached tokens cheap; keep one process alive via stream-json stdin, use `--continue`, a Flash model or `--effort low/medium`. — [forum](https://discuss.ai.google.dev/t/headless-agy-p-quota-consumption-vs-interactive-cli-on-google-ai-ultra-krw-300-000-mo/198073)
- [U/G] Forum 7 Oct 2026 reply "permitted"; but 16 to 19 Oct posts quote the FAQ as saying wrapping agy in third-party coding agents is unsupported on consumer plans (conflicting; the FAQ I opened allows calling agy from another harness but bans proxy use). — [thread](https://discuss.ai.google.dev/t/can-a-local-ai-coordinator-launch-the-official-antigravity-cli-with-subscription-sign-in/186246)

### Inferences
- [I] Claude Code calling `agy -p` for a task and reading the answer fits the permitted pattern; feeding agy output as a model backend for your own agent loop does not.

### Gaps
- No documented fair-use number for automation.

## 5. Non-Google models inside Antigravity

### Takeaway
Claude Sonnet 5.5 and Opus 5.5 (thinking) are on Pro and Ultra (not trials) on the pricing page; they sit on a separate fixed limit from Gemini, with no published size.

### Cited Findings
- [G] Pro and Ultra list "Claude Sonnet 5.5 and Opus 5.5 (thinking)"; Ultra has "full access to third-party partner models". — [antigravity.google/pricing](https://antigravity.google/pricing)
- [G] Non-Gemini models keep a separate fixed rate limit. — [May 19 post](https://antigravity.google/blog/changes-to-antigravity-plans)
- [3P] Model groups: Gemini on one side, Claude+GPT on the other, each with its own 5-hour and weekly limit. — [WebSearch summary of CLI docs, unverified](https://www.toolcolumn.com/learn/antigravity-usage-limits-by-plan)
- [U] 7 Apr 2026 Ultra: "Claude Opus consumes all my tokens in just 20 minutes" (Opus 4.6 era). — [thread](https://discuss.ai.google.dev/t/antigravity-virtually-unusable-for-non-gemini-models/138344)
- [U] 23 Jun 2026: Claude/GPT weekly 60% used vs Gemini 77% after the same sessions. — [thread](https://discuss.ai.google.dev/t/tokenomics-for-ultra-vamonos/172347)

### Gaps
- No dollar-measured Claude or GPT weekly pool in Antigravity.

## 6. Reading remaining quota non-interactively

### Takeaway
Yes, unofficially documented by users: `agy -p /usage --output-format json`.

### Cited Findings
- [U] On agy 1.5.20, the call uses 0 tokens, makes no conversation, takes about 8 to 12 s cold; output `command.data.groups[]` each with `window` (`weekly` or `5h`), `remaining_fraction`, `reset_time` (1970 sentinel = not started), `disabled`, `description`. Issue #1890 names quota keys `gemini-weekly`, `gemini-5h`. — [Fei-Craft/DS-Bot #2809](https://github.com/Fei-Craft/DS-Bot/issues/2809), [#1890](https://github.com/google-antigravity/antigravity-cli/issues/1890)
- [U] Other tools: agy-hud plugin; agent-fleet issue #217. — [agy-hud](https://github.com/franksde/agy-hud), [agent-fleet](https://github.com/kirmalyshev/agent-fleet/issues/217)
- [3P] `/usage` display step is 1%. — [GitHub #1411](https://github.com/google-antigravity/antigravity-cli/issues/1411)

### Inferences
- [I] Polling before and after a job gives exact pp per job: you can calibrate $/pp for your own account in a day.

## 7. Announced changes, Dec 2026 to early 2027

### Takeaway
None found. Google says limits are "subject to modification" and has changed them repeatedly (Dec 2025, Feb/Mar, May 2026, Nov 2026 agent weights).

### Cited Findings
- [3P] Gemini 4 Argon API price reported $2/$10 per M through 30 Nov 2026, then $4/$20 (could shift weights; unconfirmed). — [sessionwatcher.com](https://sessionwatcher.com/guides/antigravity-pricing)
- [U] Nov 2026: custom-agent 4x burn introduced in 1.5.17 and reverted 30 Nov. — [#1890](https://github.com/google-antigravity/antigravity-cli/issues/1890)

### Gaps
- No official roadmap or Dec notice found; the one Ultra-at-zero report (26 Nov) not located.

## Summary table (weekly API-priced use inside Antigravity, Gemini pool)

| Tier | Price/mo | Weekly API-priced use (low to high) | Confidence | Rests on |
|---|---|---|---|---|
| Free | $0 | not estimated | low | Google: "baseline quota refreshed weekly" |
| AI Plus | not seen | below Pro, not estimated | low | Google: "Limited" |
| AI Pro | $19.99 | $30 to $120 | medium | your 2 users' Pro measurements; custom agent about 4x lower |
| Ultra 5x | $99.99 | $450 to $600 | medium-low | 5x Google multiplier x Pro; $6/pp x 100 (tier unstated) |
| Ultra 20x | $199.99 | $1,600 to $2,400 | low-medium | 20x multiplier x Pro; one 33-min headless run implying ~$1,700 (tier unstated) |
| Extra (credits) | pay per use | n/a | low | overage-only; rate not found |

Non-Gemini (Claude Sonnet/Opus 5.5) pool in Antigravity: separate, size unknown. Weights can change in a week; 3 outage-type reports of weekly quota stuck at 0. Verify on your own account with `agy -p /usage --output-format json` before and after a job.
