package net.dumbcode.projectnublar;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Reports every package dependency that lies on a cycle, one event per package pair.
 *
 * <p>A dependency from package A to package B lies on a cycle when B also reaches A: both are in
 * one strongly connected component of the package graph. ArchUnit's own cycle rule lists single
 * cycles, and this code has too many to list them all, so a frozen list of them would change from
 * run to run. The list of dependencies on cycles is stable: a change that closes a new cycle adds
 * at least one new pair. Not thread-safe; one instance checks one set of classes.
 */
final class PackageCycleCondition extends ArchCondition<JavaClass> {
    private final String rootPackage;
    private final Map<String, Set<String>> graph = new TreeMap<>();

    /** Creates the condition for the packages under {@code rootPackage}. */
    PackageCycleCondition(String rootPackage) {
        super("not depend on a package that depends back on theirs");
        this.rootPackage = rootPackage;
    }

    @Override
    public void check(JavaClass javaClass, ConditionEvents events) {
        String from = javaClass.getPackageName();
        Set<String> targets = graph.computeIfAbsent(from, key -> new TreeSet<>());
        for (Dependency dependency : javaClass.getDirectDependenciesFromSelf()) {
            String to = dependency.getTargetClass().getBaseComponentType().getPackageName();
            if (!to.equals(from) && isOwned(to)) {
                targets.add(to);
            }
        }
    }

    @Override
    public void finish(ConditionEvents events) {
        Map<String, Integer> component = new StronglyConnected(graph).components();
        for (Map.Entry<String, Set<String>> entry : graph.entrySet()) {
            String from = entry.getKey();
            for (String to : entry.getValue()) {
                if (component.get(from).equals(component.get(to))) {
                    String message = "Package " + from + " -> " + to + " is on a cycle";
                    events.add(SimpleConditionEvent.violated(from, message));
                }
            }
        }
    }

    private boolean isOwned(String packageName) {
        return packageName.equals(rootPackage) || packageName.startsWith(rootPackage + ".");
    }

    /** Tarjan's algorithm, iterative, so a deep package chain cannot overflow the stack. */
    private static final class StronglyConnected {
        private final Map<String, Set<String>> graph;
        private final Map<String, Integer> index = new HashMap<>();
        private final Map<String, Integer> lowLink = new HashMap<>();
        private final Map<String, Integer> component = new HashMap<>();
        private final Deque<String> stack = new ArrayDeque<>();
        private final Set<String> onStack = new HashSet<>();
        private int nextIndex;

        StronglyConnected(Map<String, Set<String>> graph) {
            this.graph = graph;
        }

        /** Returns the component number of every package in the graph and of each target. */
        Map<String, Integer> components() {
            for (String start : graph.keySet()) {
                if (!index.containsKey(start)) {
                    visit(start);
                }
            }
            return component;
        }

        private void visit(String start) {
            Deque<Map.Entry<String, Iterator<String>>> work = new ArrayDeque<>();
            open(start, work);
            while (!work.isEmpty()) {
                Map.Entry<String, Iterator<String>> top = work.peek();
                String node = top.getKey();
                if (top.getValue().hasNext()) {
                    String next = top.getValue().next();
                    if (!index.containsKey(next)) {
                        open(next, work);
                    } else if (onStack.contains(next)) {
                        lowLink.merge(node, index.get(next), Math::min);
                    }
                    continue;
                }
                work.pop();
                if (!work.isEmpty()) {
                    lowLink.merge(work.peek().getKey(), lowLink.get(node), Math::min);
                }
                if (lowLink.get(node).equals(index.get(node))) {
                    close(node);
                }
            }
        }

        private void open(String node, Deque<Map.Entry<String, Iterator<String>>> work) {
            index.put(node, nextIndex);
            lowLink.put(node, nextIndex);
            nextIndex++;
            stack.push(node);
            onStack.add(node);
            Set<String> targets = graph.getOrDefault(node, Set.of());
            work.push(Map.entry(node, targets.iterator()));
        }

        private void close(String root) {
            String member;
            do {
                member = stack.pop();
                onStack.remove(member);
                component.put(member, index.get(root));
            } while (!member.equals(root));
        }
    }
}
