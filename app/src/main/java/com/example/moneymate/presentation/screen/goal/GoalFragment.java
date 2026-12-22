package com.example.moneymate.presentation.screen.goal;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.moneymate.databinding.FragmentSimpleListBinding;
import com.example.moneymate.presentation.adapter.GoalAdapter;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class GoalFragment extends Fragment {
    private FragmentSimpleListBinding binding;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentSimpleListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        GoalViewModel viewModel = new ViewModelProvider(this).get(GoalViewModel.class);
        GoalAdapter adapter = new GoalAdapter(goal -> open(goal.getId()));
        binding.rvItems.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvItems.setAdapter(adapter);
        binding.toolbar.setTitle("Mục tiêu tiết kiệm");
        binding.toolbar.setNavigationOnClickListener(v -> Navigation.findNavController(v).navigateUp());
        binding.tvEmpty.setText("Chưa có mục tiêu nào.\nNhấn + để đặt mục tiêu đầu tiên.");
        binding.fabAdd.setVisibility(View.VISIBLE);
        binding.fabAdd.setOnClickListener(v -> open(0));
        viewModel.getGoals().observe(getViewLifecycleOwner(), goals -> {
            adapter.submitList(goals);
            binding.tvEmpty.setVisibility(goals.isEmpty() ? View.VISIBLE : View.GONE);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), message ->
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show());
    }

    private void open(long id) {
        AddEditGoalDialog.create(id).show(getChildFragmentManager(), "AddEditGoalDialog");
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
