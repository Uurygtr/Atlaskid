import unittest
from datetime import date,datetime,timezone
from parent_console.analysis import aggregate,period_range,demo_rows

class AnalysisTests(unittest.TestCase):
    def test_calendar_boundaries_and_no_double_count(self):
        rows=[(datetime(2026,9,14,12,tzinfo=timezone.utc),"YouTube",30),(datetime(2026,9,14,13,tzinfo=timezone.utc),"İnternet",20),(datetime(2026,9,15,12,tzinfo=timezone.utc),"Oyun",10)]
        data=aggregate(rows,date(2026,9,14),"Günlük")
        self.assertEqual(sum(data[3].values()),50)
        self.assertEqual(sum(sum(b.values()) for b in data[2]),50)
        self.assertEqual(len(data[2]),24)
        self.assertEqual(sum(aggregate(rows,date(2026,9,14),"Haftalık")[3].values()),60)

    def test_leap_year_and_year_boundary(self):
        self.assertEqual((period_range(date(2024,2,14),"Aylık")[1]-date(2024,2,1)).days,29)
        self.assertEqual(period_range(date(2026,12,31),"Yıllık"),(date(2026,1,1),date(2027,1,1)))
        self.assertEqual(aggregate([],date(2026,9,14),"Aylık")[3],{})

    def test_demo_distribution_and_totals(self):
        rows=demo_rows(date(2026,9,14))
        for period in ("Günlük","Haftalık","Aylık","Yıllık"):
            _,_,buckets,totals,_=aggregate(rows,date(2026,9,14),period)
            self.assertEqual(sum(totals.values()),sum(sum(b.values()) for b in buckets))
