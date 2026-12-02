package com.pennytrack.app.ui;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.BarLineChartBase;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.pennytrack.app.R;
import com.pennytrack.app.data.Repo;
import com.pennytrack.app.databinding.FragmentReportsBinding;
import com.pennytrack.app.databinding.ItemLegendBinding;
import com.pennytrack.app.model.Budget;
import com.pennytrack.app.model.Transaction;
import com.pennytrack.app.util.Fmt;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Map;

public class ReportsFragment extends Fragment {
    private FragmentReportsBinding b;
    private Repo repo;
    private int year, month;
    private int cText, cSub, cGreen, cRed;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle state) {
        b = FragmentReportsBinding.inflate(inflater, container, false);
        repo = Repo.get(requireContext());
        Calendar c = Calendar.getInstance();
        year = c.get(Calendar.YEAR);
        month = c.get(Calendar.MONTH) + 1;
        cText = requireContext().getColor(R.color.text_primary);
        cSub = requireContext().getColor(R.color.text_secondary);
        cGreen = requireContext().getColor(R.color.green);
        cRed = requireContext().getColor(R.color.red);

        b.btnPrev.setOnClickListener(v -> shift(-1));
        b.btnNext.setOnClickListener(v -> shift(1));
        b.monthSelector.setOnClickListener(v ->
                MonthYearPicker.show(requireContext(), year, month, false, (y, m) -> {
                    year = y;
                    month = m;
                    refresh();
                }));

        repo.changes.observe(getViewLifecycleOwner(), v -> refresh());
        return b.getRoot();
    }

    private void shift(int d) {
        month += d;
        if (month == 0) { month = 12; year--; }
        if (month == 13) { month = 1; year++; }
        refresh();
    }

    private void refresh() {
        if (b == null) return;
        b.tvMonth.setText(Fmt.monthYear(year, month));
        long from = Fmt.monthStart(year, month), to = Fmt.monthEnd(year, month);
        double income = repo.sum(Transaction.CREDIT, from, to);
        double expense = repo.sum(Transaction.DEBIT, from, to);
        double net = income - expense;

        b.tvNet.setText(Fmt.money(net));
        b.tvNet.setTextColor(net < 0 ? cRed : cText);
        b.tvTotalIncome.setText(Fmt.money(income));
        b.tvTotalExpense.setText(Fmt.money(expense));
        if (income > 0) {
            b.tvBadge.setVisibility(View.VISIBLE);
            b.tvBadge.setText(Math.round(net / income * 100) + "% saved");
        } else {
            b.tvBadge.setVisibility(View.GONE);
        }

        drawIncomeVsExpense(income, expense);
        drawDistribution();
        drawTrend();
        drawBudgetVsActual();
    }

    // ------------------------------------------------------------------ shared styling
    private void styleAxes(BarLineChartBase<?> ch) {
        ch.getDescription().setEnabled(false);
        ch.setTouchEnabled(false);
        ch.getAxisRight().setEnabled(false);
        ch.setDrawGridBackground(false);
        ch.setExtraBottomOffset(4f);
        YAxis l = ch.getAxisLeft();
        l.setTextColor(cSub);
        l.setGridColor(0x22FFFFFF);
        l.setAxisLineColor(Color.TRANSPARENT);
        l.setAxisMinimum(0f);
        l.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float v) { return Fmt.compact(v); }
        });
        XAxis x = ch.getXAxis();
        x.setPosition(XAxis.XAxisPosition.BOTTOM);
        x.setTextColor(cSub);
        x.setDrawGridLines(false);
        x.setAxisLineColor(0x33FFFFFF);
        x.setGranularity(1f);
    }

    private void showChart(View chart, View empty, boolean hasData) {
        chart.setVisibility(hasData ? View.VISIBLE : View.GONE);
        empty.setVisibility(hasData ? View.GONE : View.VISIBLE);
    }

    // ------------------------------------------------------------------ 1. income vs expenses
    private void drawIncomeVsExpense(double income, double expense) {
        boolean has = income > 0 || expense > 0;
        showChart(b.chartIncomeExpense, b.tvEmptyIE, has);
        if (!has) return;
        List<BarEntry> es = new ArrayList<>();
        es.add(new BarEntry(0f, (float) income));
        es.add(new BarEntry(1f, (float) expense));
        BarDataSet ds = new BarDataSet(es, "Income vs Expenses");
        ds.setColors(cGreen, cRed);
        ds.setValueTextColor(cText);
        ds.setValueTextSize(11f);
        ds.setValueFormatter(new ValueFormatter() {
            @Override public String getBarLabel(BarEntry e) { return Fmt.money(e.getY()); }
        });
        BarData data = new BarData(ds);
        data.setBarWidth(0.5f);
        b.chartIncomeExpense.setData(data);
        styleAxes(b.chartIncomeExpense);
        b.chartIncomeExpense.getLegend().setEnabled(false);
        XAxis x = b.chartIncomeExpense.getXAxis();
        x.setValueFormatter(new IndexAxisValueFormatter(new String[]{"Income", "Expenses"}));
        x.setLabelCount(2);
        b.chartIncomeExpense.animateY(500);
        b.chartIncomeExpense.invalidate();
    }

    // ------------------------------------------------------------------ 2. expense distribution
    private void drawDistribution() {
        Map<String, Double> by = repo.expenseByCategory(year, month);
        showChart(b.chartPie, b.tvEmptyPie, !by.isEmpty());
        b.legendContainer.removeAllViews();
        if (by.isEmpty()) return;

        int[] palette = {0xFF86D8A5, 0xFFB9DFC6, 0xFFF5A9A0, 0xFF8A8A8E, 0xFFF7D58B, 0xFF8FB8F5, 0xFFC4A3F0, 0xFF6FD3D3};
        double total = 0;
        for (double v : by.values()) total += v;

        List<PieEntry> es = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();
        int i = 0;
        for (Map.Entry<String, Double> e : by.entrySet()) {
            es.add(new PieEntry(e.getValue().floatValue(), e.getKey()));
            int col = palette[i % palette.length];
            colors.add(col);

            ItemLegendBinding lb = ItemLegendBinding.inflate(getLayoutInflater(), b.legendContainer, false);
            GradientDrawable dot = new GradientDrawable();
            dot.setShape(GradientDrawable.OVAL);
            dot.setColor(col);
            lb.viewDot.setBackground(dot);
            lb.tvLegendName.setText(e.getKey());
            lb.tvLegendValue.setText(Math.round(e.getValue() / total * 100) + "% \u00B7 " + Fmt.money(e.getValue()));
            b.legendContainer.addView(lb.getRoot());
            i++;
        }
        PieDataSet ds = new PieDataSet(es, "");
        ds.setColors(colors);
        ds.setSliceSpace(2f);
        ds.setDrawValues(false);
        b.chartPie.setData(new PieData(ds));
        b.chartPie.setDrawHoleEnabled(true);
        b.chartPie.setHoleRadius(68f);
        b.chartPie.setTransparentCircleRadius(0f);
        b.chartPie.setHoleColor(Color.TRANSPARENT);
        b.chartPie.setDrawEntryLabels(false);
        b.chartPie.getLegend().setEnabled(false);
        b.chartPie.getDescription().setEnabled(false);
        b.chartPie.setTouchEnabled(false);
        b.chartPie.setCenterText("Total\nRs. " + Fmt.kilo(total));
        b.chartPie.setCenterTextColor(cText);
        b.chartPie.setCenterTextSize(14f);
        b.chartPie.animateY(500);
        b.chartPie.invalidate();
    }

    // ------------------------------------------------------------------ 3. six month trend
    private void drawTrend() {
        final String[] labels = new String[6];
        List<Entry> es = new ArrayList<>();
        double[] vals = new double[6];
        int cy = year, cm = month;
        boolean has = false;
        for (int i = 5; i >= 0; i--) {
            labels[i] = Fmt.monthShort(cm);
            vals[i] = repo.sum(Transaction.DEBIT, Fmt.monthStart(cy, cm), Fmt.monthEnd(cy, cm));
            if (vals[i] > 0) has = true;
            cm--;
            if (cm == 0) { cm = 12; cy--; }
        }
        showChart(b.chartTrend, b.tvEmptyTrend, has);
        if (!has) return;
        for (int i = 0; i < 6; i++) es.add(new Entry(i, (float) vals[i]));

        LineDataSet ds = new LineDataSet(es, "Expenses");
        ds.setColor(cGreen);
        ds.setCircleColor(cGreen);
        ds.setCircleHoleColor(requireContext().getColor(R.color.card));
        ds.setCircleRadius(4f);
        ds.setLineWidth(2.5f);
        ds.setMode(LineDataSet.Mode.LINEAR);
        ds.setDrawValues(true);
        ds.setValueTextColor(cText);
        ds.setValueTextSize(10f);
        ds.setValueFormatter(new ValueFormatter() {
            @Override public String getPointLabel(Entry e) { return e.getY() > 0 ? Fmt.compact(e.getY()) : ""; }
        });
        b.chartTrend.setData(new LineData(ds));
        styleAxes(b.chartTrend);
        b.chartTrend.getLegend().setEnabled(false);
        XAxis x = b.chartTrend.getXAxis();
        x.setValueFormatter(new IndexAxisValueFormatter(labels));
        x.setLabelCount(6);
        x.setAxisMinimum(-0.3f);
        x.setAxisMaximum(5.3f);
        b.chartTrend.animateX(500);
        b.chartTrend.invalidate();
    }

    // ------------------------------------------------------------------ 4. budget vs actual
    private void drawBudgetVsActual() {
        List<Budget> budgets = repo.getBudgets(year, month);
        showChart(b.chartBudget, b.tvEmptyBudget, !budgets.isEmpty());
        if (budgets.isEmpty()) return;

        final int n = budgets.size();
        final String[] names = new String[n];
        List<BarEntry> be = new ArrayList<>();
        List<BarEntry> ae = new ArrayList<>();
        List<Integer> actualColors = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            Budget bd = budgets.get(i);
            double spent = repo.spentInCategory(bd.category, year, month, null);
            names[i] = bd.category.length() > 8 ? bd.category.substring(0, 7) + "." : bd.category;
            be.add(new BarEntry(i, (float) bd.amount));
            ae.add(new BarEntry(i, (float) spent));
            actualColors.add(spent > bd.amount ? cRed : cGreen);
        }
        BarDataSet budgetSet = new BarDataSet(be, "Budget");
        budgetSet.setColor(requireContext().getColor(R.color.grey_bar));
        budgetSet.setDrawValues(false);
        BarDataSet actualSet = new BarDataSet(ae, "Actual");
        actualSet.setColors(actualColors);
        actualSet.setDrawValues(false);

        BarData data = new BarData(budgetSet, actualSet);
        data.setBarWidth(0.35f);
        b.chartBudget.setData(data);
        styleAxes(b.chartBudget);

        XAxis x = b.chartBudget.getXAxis();
        x.setAxisMinimum(0f);
        x.setAxisMaximum(n);
        x.setCenterAxisLabels(true);
        x.setLabelCount(n);
        x.setValueFormatter(new ValueFormatter() {
            @Override public String getFormattedValue(float v) {
                int i = (int) v;
                return i >= 0 && i < n ? names[i] : "";
            }
        });
        b.chartBudget.groupBars(0f, 0.2f, 0.05f);

        Legend lg = b.chartBudget.getLegend();
        lg.setEnabled(true);
        lg.setTextColor(cSub);
        lg.setVerticalAlignment(Legend.LegendVerticalAlignment.TOP);
        lg.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        lg.setDrawInside(false);
        b.chartBudget.animateY(500);
        b.chartBudget.invalidate();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
