# Case Study Scenarios to discuss

## Scenario 1: Cost Allocation and Tracking
**Situation**: The company needs to track and allocate costs accurately across different Warehouses and Stores. The costs include labor, inventory, transportation, and overhead expenses.

**Task**: Discuss the challenges in accurately tracking and allocating costs in a fulfillment environment. Think about what are important considerations for this, what are previous experiences that you have you could related to this problem and elaborate some questions and considerations

**Questions you may have and considerations:**

**Key Challenges & Considerations:**
- **Granularity vs. Complexity**: Deciding the right level of cost attribution (per warehouse, per product type, per order, or even per picking wave). Too coarse hides problems; too fine creates massive data and reconciliation overhead.
- **Shared Resources**: Many costs (labor, utilities, management overhead) are shared across warehouses and stores. Arbitrary allocation keys (square footage, volume, headcount) often distort reality.
- **Data Integration**: True accuracy requires pulling data from WMS, TMS, HR/payroll, and finance systems that were never designed to talk to each other.
- **Behavioral Impact**: Cost allocation models heavily influence operational decisions. A poorly designed model can incentivize local optimization at the expense of global efficiency.

**Questions I would ask the business:**
- What decisions will this cost data actually drive? (Pricing, network design, automation investment, or just reporting?)
- How frequently do we need this data to be accurate — monthly for finance, or daily/weekly for operations?
- Do we need full activity-based costing, or would a simpler contribution margin view per fulfillment node be more actionable?

**My recommended starting point**: Begin with a pragmatic model focused on *controllable* costs per warehouse (direct labor, outbound transportation, packaging) rather than trying to allocate every overhead dollar perfectly from day one. This delivers faster value while we mature the data foundation.

## Scenario 2: Cost Optimization Strategies
**Situation**: The company wants to identify and implement cost optimization strategies for its fulfillment operations. The goal is to reduce overall costs without compromising service quality.

**Task**: Discuss potential cost optimization strategies for fulfillment operations and expected outcomes from that. How would you identify, prioritize and implement these strategies?

**Questions you may have and considerations:**

**High-Impact Levers I Would Explore:**
1. **Network & Inventory Positioning** — Reduce transportation cost by moving inventory closer to demand clusters (this is where good warehouse location data and replacement logic becomes strategically important).
2. **Labor Productivity** — Picking is usually the largest variable cost. Focus on slotting optimization, pick-path algorithms, and labor management systems before headcount reduction.
3. **Mode & Carrier Mix** — Small, frequent shipments are expensive. Consolidating outbound loads and negotiating better parcel vs. LTL thresholds often yields quick wins.
4. **Automation ROI Discipline** — Not every process should be automated. I would prioritize processes with high volume + high variability in labor time.

**Prioritization Framework:**
- Impact (annual € savings) × Feasibility (time + risk + capital) × Strategic Alignment.
- Quick wins (low capital, <6 months) vs. structural changes (network redesign, major automation).

**Expected Outcomes:**
- 8–15% reduction in fulfillment cost per unit is realistic in most mature operations without hurting service levels, if you focus on the right levers.
- The biggest risk is "cost cutting" that increases returns or damages customer experience — service level must remain a hard constraint.

## Scenario 3: Integration with Financial Systems
**Situation**: The Cost Control Tool needs to integrate with existing financial systems to ensure accurate and timely cost data. The integration should support real-time data synchronization and reporting.

**Task**: Discuss the importance of integrating the Cost Control Tool with financial systems. What benefits the company would have from that and how would you ensure seamless integration and data synchronization?

**Questions you may have and considerations:**

**Why This Integration Matters:**
- **Single Source of Truth**: Operations and Finance often argue about "the numbers." A proper integration removes the reconciliation tax and builds trust.
- **Faster Close & Decision Making**: Monthly manual exports and Excel reconciliations delay insight. Real-time or daily feeds allow operations to act on cost trends within days, not weeks.
- **Auditability & Compliance**: Finance needs traceable, auditable cost flows. The warehouse system must be able to explain how every euro was derived.

**Integration Approach I Would Recommend:**
- Prefer **event-driven** over nightly batch where possible (e.g., post goods issue events feeding cost events).
- Use a clear **domain event** or **fact table** model in the operational system so finance can subscribe to the right granularity.
- Implement **reconciliation controls** (daily control totals, exception queues) — integration is only as good as its ability to surface when data is missing or inconsistent.
- Consider an **integration layer** (iPaaS or lightweight middleware) rather than direct point-to-point connections to the ERP.

**Risk to Call Out**: Over-engineering "real-time" when daily is sufficient for most cost control use cases. The cost of complexity can easily exceed the benefit.

## Scenario 4: Budgeting and Forecasting
**Situation**: The company needs to develop budgeting and forecasting capabilities for its fulfillment operations. The goal is to predict future costs and allocate resources effectively.

**Task**: Discuss the importance of budgeting and forecasting in fulfillment operations and what would you take into account designing a system to support accurate budgeting and forecasting?

**Questions you may have and considerations:**

**Why Forecasting Is Particularly Hard in Fulfillment:**
- Volume is highly variable (promotions, seasonality, new product launches, returns spikes).
- Cost structure is semi-variable (labor can be flexed, but with notice periods and training curves; automation is fixed cost).
- Network changes (new warehouses, warehouse replacements) completely change the cost baseline.

**Design Principles I Would Apply:**
- **Driver-based modeling** over pure historical extrapolation. Forecast should be driven by: expected orders, units per order, returns rate, mix shift, new warehouse ramp-up curves, etc.
- Separate **fixed, variable, and step-fixed** costs clearly.
- Build **scenario planning** capability (best case / base / worst case) because fulfillment is exposed to external shocks.
- Include **ramp-up and learning curves** when opening or replacing warehouses (costs are rarely linear in the first 6–12 months).

**What Good Looks Like:**
A system that lets operations leaders answer: "If we grow 18% next year and open a new site in Q3, what will our cost per unit look like in Q4?" — instead of just producing a single annual number.

## Scenario 5: Cost Control in Warehouse Replacement
**Situation**: The company is planning to replace an existing Warehouse with a new one. The new Warehouse will reuse the Business Unit Code of the old Warehouse. The old Warehouse will be archived, but its cost history must be preserved.

**Task**: Discuss the cost control aspects of replacing a Warehouse. Why is it important to preserve cost history and how this relates to keeping the new Warehouse operation within budget?

**Questions you may have and considerations:**

**Why Preserving Cost History Is Critical:**
- **Baseline for Performance Management**: The new warehouse must be measured against the old one's performance, not against an arbitrary target. Without history, it is impossible to know if the replacement actually delivered the expected efficiency gains.
- **Budget Continuity**: Finance usually sets budgets at the Business Unit Code level. Reusing the code makes sense for P&L continuity, but only if historical trends remain visible for variance analysis.
- **Learning & Accountability**: Replacement projects are expensive. Being able to compare pre- and post-replacement cost per unit, labor productivity, and transportation cost is essential to evaluate whether the investment case was achieved.

**How the Technical Design Should Support This:**
- The system must support **multiple active periods** for the same Business Unit Code (one archived, one active).
- Cost reporting and forecasting tools must be able to select a "Business Unit Code view" that includes historical data from archived warehouses.
- When doing the replacement, there should be a clear **cut-over period** with dual reporting for a transition window so the new operation isn't unfairly compared during ramp-up.

**My view**: The decision to reuse the Business Unit Code is correct for financial continuity, but it increases the importance of having strong **effective dating** and **archive semantics** in the operational system (exactly the kind of thinking that went into the archive/replace implementation in this codebase). Without it, finance and operations will fight over "which numbers are real" for years after every replacement.

## Instructions for Candidates
Before starting the case study, read the [BRIEFING.md](BRIEFING.md) to quickly understand the domain, entities, business rules, and other relevant details.

**Analyze the Scenarios**: Carefully analyze each scenario and consider the tasks provided. To make informed decisions about the project's scope and ensure valuable outcomes, what key information would you seek to gather before defining the boundaries of the work? Your goal is to bridge technical aspects with business value, bringing a high level discussion; no need to deep dive.
